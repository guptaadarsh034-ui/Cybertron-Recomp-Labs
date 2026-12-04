#include <jni.h>
#include <vulkan/vulkan.h>

#include <cmath>
#include <cstdint>
#include <sstream>
#include <string>
#include <vector>

namespace {
std::string vkError(const char* stage, VkResult result) {
    std::ostringstream out;
    out << stage << " failed (VkResult " << static_cast<int>(result) << ")";
    return out.str();
}

uint32_t findMemoryType(VkPhysicalDevice physical, uint32_t bits,
                        VkMemoryPropertyFlags required) {
    VkPhysicalDeviceMemoryProperties props{};
    vkGetPhysicalDeviceMemoryProperties(physical, &props);
    for (uint32_t i = 0; i < props.memoryTypeCount; ++i) {
        if ((bits & (1u << i)) != 0 &&
            (props.memoryTypes[i].propertyFlags & required) == required) return i;
    }
    return UINT32_MAX;
}

std::string testOffscreenClear(VkPhysicalDevice physical) {
    VkPhysicalDeviceProperties props{};
    vkGetPhysicalDeviceProperties(physical, &props);
    VkFormatProperties formatProps{};
    vkGetPhysicalDeviceFormatProperties(physical, VK_FORMAT_R8G8B8A8_UNORM, &formatProps);
    const VkFormatFeatureFlags needed = VK_FORMAT_FEATURE_TRANSFER_SRC_BIT |
                                        VK_FORMAT_FEATURE_TRANSFER_DST_BIT;
    if ((formatProps.optimalTilingFeatures & needed) != needed) {
        return "Off-screen test unavailable: RGBA8 optimal image lacks transfer source/destination support.";
    }

    uint32_t queueCount = 0;
    vkGetPhysicalDeviceQueueFamilyProperties(physical, &queueCount, nullptr);
    std::vector<VkQueueFamilyProperties> queues(queueCount);
    vkGetPhysicalDeviceQueueFamilyProperties(physical, &queueCount, queues.data());
    uint32_t queueIndex = UINT32_MAX;
    for (uint32_t i = 0; i < queueCount; ++i) {
        if (queues[i].queueCount > 0 &&
            (queues[i].queueFlags & VK_QUEUE_GRAPHICS_BIT) != 0) {
            queueIndex = i;
            break;
        }
    }
    if (queueIndex == UINT32_MAX) return "Off-screen test unavailable: no graphics queue family.";

    float priority = 1.0f;
    VkDeviceQueueCreateInfo queueInfo{};
    queueInfo.sType = VK_STRUCTURE_TYPE_DEVICE_QUEUE_CREATE_INFO;
    queueInfo.queueFamilyIndex = queueIndex;
    queueInfo.queueCount = 1;
    queueInfo.pQueuePriorities = &priority;

    VkDeviceCreateInfo deviceInfo{};
    deviceInfo.sType = VK_STRUCTURE_TYPE_DEVICE_CREATE_INFO;
    deviceInfo.queueCreateInfoCount = 1;
    deviceInfo.pQueueCreateInfos = &queueInfo;

    VkDevice device = VK_NULL_HANDLE;
    VkResult result = vkCreateDevice(physical, &deviceInfo, nullptr, &device);
    if (result != VK_SUCCESS) return vkError("vkCreateDevice", result);

    VkQueue queue = VK_NULL_HANDLE;
    vkGetDeviceQueue(device, queueIndex, 0, &queue);
    VkImage image = VK_NULL_HANDLE;
    VkDeviceMemory imageMemory = VK_NULL_HANDLE;
    VkBuffer buffer = VK_NULL_HANDLE;
    VkDeviceMemory bufferMemory = VK_NULL_HANDLE;
    VkCommandPool commandPool = VK_NULL_HANDLE;
    VkFence fence = VK_NULL_HANDLE;
    bool mapped = false;
    void* mappedData = nullptr;
    std::string failure;

    auto cleanup = [&]() {
        if (mapped && bufferMemory != VK_NULL_HANDLE) vkUnmapMemory(device, bufferMemory);
        if (fence != VK_NULL_HANDLE) vkDestroyFence(device, fence, nullptr);
        if (commandPool != VK_NULL_HANDLE) vkDestroyCommandPool(device, commandPool, nullptr);
        if (buffer != VK_NULL_HANDLE) vkDestroyBuffer(device, buffer, nullptr);
        if (bufferMemory != VK_NULL_HANDLE) vkFreeMemory(device, bufferMemory, nullptr);
        if (image != VK_NULL_HANDLE) vkDestroyImage(device, image, nullptr);
        if (imageMemory != VK_NULL_HANDLE) vkFreeMemory(device, imageMemory, nullptr);
        if (device != VK_NULL_HANDLE) {
            vkDeviceWaitIdle(device);
            vkDestroyDevice(device, nullptr);
        }
    };
    auto fail = [&](const char* stage, VkResult value) {
        failure = vkError(stage, value);
        cleanup();
        return failure;
    };

    VkImageCreateInfo imageInfo{};
    imageInfo.sType = VK_STRUCTURE_TYPE_IMAGE_CREATE_INFO;
    imageInfo.imageType = VK_IMAGE_TYPE_2D;
    imageInfo.format = VK_FORMAT_R8G8B8A8_UNORM;
    imageInfo.extent = {64, 64, 1};
    imageInfo.mipLevels = 1;
    imageInfo.arrayLayers = 1;
    imageInfo.samples = VK_SAMPLE_COUNT_1_BIT;
    imageInfo.tiling = VK_IMAGE_TILING_OPTIMAL;
    imageInfo.usage = VK_IMAGE_USAGE_TRANSFER_DST_BIT | VK_IMAGE_USAGE_TRANSFER_SRC_BIT;
    imageInfo.sharingMode = VK_SHARING_MODE_EXCLUSIVE;
    imageInfo.initialLayout = VK_IMAGE_LAYOUT_UNDEFINED;
    result = vkCreateImage(device, &imageInfo, nullptr, &image);
    if (result != VK_SUCCESS) return fail("vkCreateImage", result);

    VkMemoryRequirements imageReq{};
    vkGetImageMemoryRequirements(device, image, &imageReq);
    uint32_t imageType = findMemoryType(physical, imageReq.memoryTypeBits,
                                        VK_MEMORY_PROPERTY_DEVICE_LOCAL_BIT);
    if (imageType == UINT32_MAX) {
        cleanup();
        return "Off-screen test failed: no compatible device-local image memory type.";
    }
    VkMemoryAllocateInfo imageAlloc{};
    imageAlloc.sType = VK_STRUCTURE_TYPE_MEMORY_ALLOCATE_INFO;
    imageAlloc.allocationSize = imageReq.size;
    imageAlloc.memoryTypeIndex = imageType;
    result = vkAllocateMemory(device, &imageAlloc, nullptr, &imageMemory);
    if (result != VK_SUCCESS) return fail("vkAllocateMemory(image)", result);
    result = vkBindImageMemory(device, image, imageMemory, 0);
    if (result != VK_SUCCESS) return fail("vkBindImageMemory", result);

    constexpr VkDeviceSize dataSize = 64u * 64u * 4u;
    VkBufferCreateInfo bufferInfo{};
    bufferInfo.sType = VK_STRUCTURE_TYPE_BUFFER_CREATE_INFO;
    bufferInfo.size = dataSize;
    bufferInfo.usage = VK_BUFFER_USAGE_TRANSFER_DST_BIT;
    bufferInfo.sharingMode = VK_SHARING_MODE_EXCLUSIVE;
    result = vkCreateBuffer(device, &bufferInfo, nullptr, &buffer);
    if (result != VK_SUCCESS) return fail("vkCreateBuffer", result);

    VkMemoryRequirements bufferReq{};
    vkGetBufferMemoryRequirements(device, buffer, &bufferReq);
    uint32_t bufferType = findMemoryType(physical, bufferReq.memoryTypeBits,
        VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT | VK_MEMORY_PROPERTY_HOST_COHERENT_BIT);
    if (bufferType == UINT32_MAX) {
        cleanup();
        return "Off-screen test unavailable: no host-visible coherent readback memory type.";
    }
    VkMemoryAllocateInfo bufferAlloc{};
    bufferAlloc.sType = VK_STRUCTURE_TYPE_MEMORY_ALLOCATE_INFO;
    bufferAlloc.allocationSize = bufferReq.size;
    bufferAlloc.memoryTypeIndex = bufferType;
    result = vkAllocateMemory(device, &bufferAlloc, nullptr, &bufferMemory);
    if (result != VK_SUCCESS) return fail("vkAllocateMemory(readback)", result);
    result = vkBindBufferMemory(device, buffer, bufferMemory, 0);
    if (result != VK_SUCCESS) return fail("vkBindBufferMemory", result);

    VkCommandPoolCreateInfo poolInfo{};
    poolInfo.sType = VK_STRUCTURE_TYPE_COMMAND_POOL_CREATE_INFO;
    poolInfo.queueFamilyIndex = queueIndex;
    poolInfo.flags = VK_COMMAND_POOL_CREATE_TRANSIENT_BIT;
    result = vkCreateCommandPool(device, &poolInfo, nullptr, &commandPool);
    if (result != VK_SUCCESS) return fail("vkCreateCommandPool", result);

    VkCommandBufferAllocateInfo commandAlloc{};
    commandAlloc.sType = VK_STRUCTURE_TYPE_COMMAND_BUFFER_ALLOCATE_INFO;
    commandAlloc.commandPool = commandPool;
    commandAlloc.level = VK_COMMAND_BUFFER_LEVEL_PRIMARY;
    commandAlloc.commandBufferCount = 1;
    VkCommandBuffer command = VK_NULL_HANDLE;
    result = vkAllocateCommandBuffers(device, &commandAlloc, &command);
    if (result != VK_SUCCESS) return fail("vkAllocateCommandBuffers", result);

    VkCommandBufferBeginInfo beginInfo{};
    beginInfo.sType = VK_STRUCTURE_TYPE_COMMAND_BUFFER_BEGIN_INFO;
    beginInfo.flags = VK_COMMAND_BUFFER_USAGE_ONE_TIME_SUBMIT_BIT;
    result = vkBeginCommandBuffer(command, &beginInfo);
    if (result != VK_SUCCESS) return fail("vkBeginCommandBuffer", result);

    VkImageMemoryBarrier toDst{};
    toDst.sType = VK_STRUCTURE_TYPE_IMAGE_MEMORY_BARRIER;
    toDst.dstAccessMask = VK_ACCESS_TRANSFER_WRITE_BIT;
    toDst.oldLayout = VK_IMAGE_LAYOUT_UNDEFINED;
    toDst.newLayout = VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL;
    toDst.srcQueueFamilyIndex = VK_QUEUE_FAMILY_IGNORED;
    toDst.dstQueueFamilyIndex = VK_QUEUE_FAMILY_IGNORED;
    toDst.image = image;
    toDst.subresourceRange = {VK_IMAGE_ASPECT_COLOR_BIT, 0, 1, 0, 1};
    vkCmdPipelineBarrier(command, VK_PIPELINE_STAGE_TOP_OF_PIPE_BIT,
        VK_PIPELINE_STAGE_TRANSFER_BIT, 0, 0, nullptr, 0, nullptr, 1, &toDst);

    VkClearColorValue clear{};
    clear.float32[0] = 0.25f;
    clear.float32[1] = 0.50f;
    clear.float32[2] = 0.75f;
    clear.float32[3] = 1.00f;
    VkImageSubresourceRange range{VK_IMAGE_ASPECT_COLOR_BIT, 0, 1, 0, 1};
    vkCmdClearColorImage(command, image, VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL, &clear, 1, &range);

    VkImageMemoryBarrier toSrc{};
    toSrc.sType = VK_STRUCTURE_TYPE_IMAGE_MEMORY_BARRIER;
    toSrc.srcAccessMask = VK_ACCESS_TRANSFER_WRITE_BIT;
    toSrc.dstAccessMask = VK_ACCESS_TRANSFER_READ_BIT;
    toSrc.oldLayout = VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL;
    toSrc.newLayout = VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL;
    toSrc.srcQueueFamilyIndex = VK_QUEUE_FAMILY_IGNORED;
    toSrc.dstQueueFamilyIndex = VK_QUEUE_FAMILY_IGNORED;
    toSrc.image = image;
    toSrc.subresourceRange = range;
    vkCmdPipelineBarrier(command, VK_PIPELINE_STAGE_TRANSFER_BIT,
        VK_PIPELINE_STAGE_TRANSFER_BIT, 0, 0, nullptr, 0, nullptr, 1, &toSrc);

    VkBufferImageCopy copy{};
    copy.bufferOffset = 0;
    copy.bufferRowLength = 0;
    copy.bufferImageHeight = 0;
    copy.imageSubresource = {VK_IMAGE_ASPECT_COLOR_BIT, 0, 0, 1};
    copy.imageOffset = {0, 0, 0};
    copy.imageExtent = {64, 64, 1};
    vkCmdCopyImageToBuffer(command, image, VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL, buffer, 1, &copy);

    VkBufferMemoryBarrier hostBarrier{};
    hostBarrier.sType = VK_STRUCTURE_TYPE_BUFFER_MEMORY_BARRIER;
    hostBarrier.srcAccessMask = VK_ACCESS_TRANSFER_WRITE_BIT;
    hostBarrier.dstAccessMask = VK_ACCESS_HOST_READ_BIT;
    hostBarrier.srcQueueFamilyIndex = VK_QUEUE_FAMILY_IGNORED;
    hostBarrier.dstQueueFamilyIndex = VK_QUEUE_FAMILY_IGNORED;
    hostBarrier.buffer = buffer;
    hostBarrier.offset = 0;
    hostBarrier.size = dataSize;
    vkCmdPipelineBarrier(command, VK_PIPELINE_STAGE_TRANSFER_BIT,
        VK_PIPELINE_STAGE_HOST_BIT, 0, 0, nullptr, 1, &hostBarrier, 0, nullptr);

    result = vkEndCommandBuffer(command);
    if (result != VK_SUCCESS) return fail("vkEndCommandBuffer", result);

    VkFenceCreateInfo fenceInfo{};
    fenceInfo.sType = VK_STRUCTURE_TYPE_FENCE_CREATE_INFO;
    result = vkCreateFence(device, &fenceInfo, nullptr, &fence);
    if (result != VK_SUCCESS) return fail("vkCreateFence", result);
    VkSubmitInfo submit{};
    submit.sType = VK_STRUCTURE_TYPE_SUBMIT_INFO;
    submit.commandBufferCount = 1;
    submit.pCommandBuffers = &command;
    result = vkQueueSubmit(queue, 1, &submit, fence);
    if (result != VK_SUCCESS) return fail("vkQueueSubmit", result);
    result = vkWaitForFences(device, 1, &fence, VK_TRUE, 5000000000ULL);
    if (result != VK_SUCCESS) return fail("vkWaitForFences", result);

    result = vkMapMemory(device, bufferMemory, 0, dataSize, 0, &mappedData);
    if (result != VK_SUCCESS) return fail("vkMapMemory", result);
    mapped = true;
    const auto* pixel = static_cast<const uint8_t*>(mappedData);
    const int expected[4] = {64, 128, 191, 255};
    bool matches = true;
    for (int i = 0; i < 4; ++i) {
        if (std::abs(static_cast<int>(pixel[i]) - expected[i]) > 1) matches = false;
    }
    std::ostringstream report;
    report << "Off-screen Vulkan clear/copy: " << (matches ? "PASS" : "FAIL")
           << "\nReadback first pixel RGBA: "
           << static_cast<int>(pixel[0]) << ", " << static_cast<int>(pixel[1]) << ", "
           << static_cast<int>(pixel[2]) << ", " << static_cast<int>(pixel[3])
           << "\nExpected approximately: 64, 128, 191, 255"
           << "\nQueue family: " << queueIndex << "; image: 64x64 RGBA8";
    cleanup();
    return report.str();
}

std::string runProbe() {
    uint32_t loaderVersion = VK_API_VERSION_1_0;
    auto enumerateVersion = reinterpret_cast<PFN_vkEnumerateInstanceVersion>(
        vkGetInstanceProcAddr(VK_NULL_HANDLE, "vkEnumerateInstanceVersion"));
    if (enumerateVersion != nullptr) {
        const VkResult versionResult = enumerateVersion(&loaderVersion);
        if (versionResult != VK_SUCCESS) return vkError("vkEnumerateInstanceVersion", versionResult);
    }

    VkApplicationInfo appInfo{};
    appInfo.sType = VK_STRUCTURE_TYPE_APPLICATION_INFO;
    appInfo.pApplicationName = "Cybertron Recomp Labs";
    appInfo.applicationVersion = 1;
    appInfo.pEngineName = "Cybertron Vulkan Diagnostic";
    appInfo.engineVersion = 1;
    appInfo.apiVersion = loaderVersion < VK_API_VERSION_1_1 ? loaderVersion : VK_API_VERSION_1_1;

    VkInstanceCreateInfo createInfo{};
    createInfo.sType = VK_STRUCTURE_TYPE_INSTANCE_CREATE_INFO;
    createInfo.pApplicationInfo = &appInfo;
    VkInstance instance = VK_NULL_HANDLE;
    VkResult result = vkCreateInstance(&createInfo, nullptr, &instance);
    if (result != VK_SUCCESS) return vkError("vkCreateInstance", result);

    std::ostringstream out;
    out << "Loader API: " << VK_VERSION_MAJOR(loaderVersion) << "."
        << VK_VERSION_MINOR(loaderVersion) << "." << VK_VERSION_PATCH(loaderVersion);

    uint32_t count = 0;
    result = vkEnumeratePhysicalDevices(instance, &count, nullptr);
    if (result != VK_SUCCESS || count == 0) {
        vkDestroyInstance(instance, nullptr);
        if (result != VK_SUCCESS) return vkError("vkEnumeratePhysicalDevices", result);
        return out.str() + "\nNo Vulkan physical devices were enumerated.";
    }
    std::vector<VkPhysicalDevice> devices(count);
    result = vkEnumeratePhysicalDevices(instance, &count, devices.data());
    if (result != VK_SUCCESS) {
        vkDestroyInstance(instance, nullptr);
        return vkError("vkEnumeratePhysicalDevices(list)", result);
    }

    for (uint32_t i = 0; i < count; ++i) {
        VkPhysicalDeviceProperties props{};
        vkGetPhysicalDeviceProperties(devices[i], &props);
        out << "\nDevice " << i << ": " << props.deviceName
            << "\n  vendorID=0x" << std::hex << props.vendorID
            << " deviceID=0x" << props.deviceID << std::dec
            << "\n  deviceType=" << static_cast<int>(props.deviceType)
            << "\n  API=" << VK_VERSION_MAJOR(props.apiVersion) << "."
            << VK_VERSION_MINOR(props.apiVersion) << "." << VK_VERSION_PATCH(props.apiVersion)
            << "\n  driverVersion=" << props.driverVersion;

        uint32_t extensionCount = 0;
        VkResult extResult = vkEnumerateDeviceExtensionProperties(devices[i], nullptr, &extensionCount, nullptr);
        if (extResult == VK_SUCCESS) {
            std::vector<VkExtensionProperties> extensions(extensionCount);
            extResult = vkEnumerateDeviceExtensionProperties(devices[i], nullptr, &extensionCount, extensions.data());
            if (extResult == VK_SUCCESS) out << "\n  deviceExtensions=" << extensionCount;
        }
        out << "\n" << testOffscreenClear(devices[i]);
    }
    vkDestroyInstance(instance, nullptr);
    out << "\nVulkan diagnostic complete. A passing off-screen test does not prove surface presentation, DXVK, or game compatibility.";
    return out.str();
}
}  // namespace

extern "C" JNIEXPORT jstring JNICALL
Java_com_cybertron_recomplabs_MainActivity_nativeVulkanReport(JNIEnv* env, jobject) {
    const std::string report = runProbe();
    return env->NewStringUTF(report.c_str());
}
