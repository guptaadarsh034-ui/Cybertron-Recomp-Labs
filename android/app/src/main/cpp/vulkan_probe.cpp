#include <jni.h>
#include <vulkan/vulkan.h>
#include <sstream>
#include <string>
#include <vector>

namespace {
std::string vkError(const char* stage, VkResult result) {
    std::ostringstream out;
    out << stage << " failed (VkResult " << static_cast<int>(result) << ")";
    return out.str();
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
        if (extResult != VK_SUCCESS) {
            out << "\n  extension query failed: " << static_cast<int>(extResult);
            continue;
        }
        std::vector<VkExtensionProperties> extensions(extensionCount);
        extResult = vkEnumerateDeviceExtensionProperties(devices[i], nullptr, &extensionCount, extensions.data());
        if (extResult != VK_SUCCESS) {
            out << "\n  extension list failed: " << static_cast<int>(extResult);
            continue;
        }
        out << "\n  deviceExtensions=" << extensionCount;
        const char* interesting[] = { "VK_KHR_swapchain", "VK_KHR_maintenance1",
            "VK_KHR_timeline_semaphore", "VK_EXT_descriptor_indexing", "VK_KHR_buffer_device_address" };
        for (const char* wanted : interesting) {
            for (const auto& ext : extensions) {
                if (std::string(ext.extensionName) == wanted) { out << "\n    " << wanted; break; }
            }
        }
    }

    vkDestroyInstance(instance, nullptr);
    out << "\nProbe result: Vulkan instance and physical-device enumeration succeeded.";
    out << "\nThis does not prove renderer, DXVK, or game compatibility.";
    return out.str();
}
}  // namespace

extern "C" JNIEXPORT jstring JNICALL
Java_com_cybertron_recomplabs_MainActivity_nativeVulkanReport(JNIEnv* env, jobject) {
    const std::string report = runProbe();
    return env->NewStringUTF(report.c_str());
}
