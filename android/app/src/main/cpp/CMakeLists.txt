cmake_minimum_required(VERSION 3.22.1)
project(cybertron_vulkan_probe LANGUAGES CXX)

add_library(vulkan_probe SHARED vulkan_probe.cpp)
find_library(ANDROID_VULKAN_LIBRARY vulkan REQUIRED)
target_compile_features(vulkan_probe PRIVATE cxx_std_17)
target_compile_options(vulkan_probe PRIVATE -Wall -Wextra -Werror=return-type)
target_link_libraries(vulkan_probe PRIVATE ${ANDROID_VULKAN_LIBRARY})
