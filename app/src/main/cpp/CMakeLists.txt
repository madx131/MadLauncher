cmake_minimum_required(VERSION 3.22.1)
project(madllama C CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

# On-device chat for MAD's AI Assistant. llama.cpp is a git submodule pinned to a release tag.
# arm64 only: older 32-bit builds get a stub that reports "not supported".
if(ANDROID_ABI STREQUAL "arm64-v8a")
    set(BUILD_SHARED_LIBS ON CACHE BOOL "" FORCE)
    set(LLAMA_BUILD_COMMON OFF CACHE BOOL "" FORCE)
    set(LLAMA_BUILD_TESTS OFF CACHE BOOL "" FORCE)
    set(LLAMA_BUILD_TOOLS OFF CACHE BOOL "" FORCE)
    set(LLAMA_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
    set(LLAMA_BUILD_SERVER OFF CACHE BOOL "" FORCE)
    set(LLAMA_BUILD_APP OFF CACHE BOOL "" FORCE)
    set(LLAMA_OPENSSL OFF CACHE BOOL "" FORCE)
    set(GGML_OPENMP OFF CACHE BOOL "" FORCE)
    set(GGML_NATIVE OFF CACHE BOOL "" FORCE)
    # One CPU backend per Arm feature level, picked at runtime (Note 7 class phones still work).
    set(GGML_BACKEND_DL ON CACHE BOOL "" FORCE)
    set(GGML_CPU_ALL_VARIANTS ON CACHE BOOL "" FORCE)

    add_subdirectory(llama.cpp build-llama)

    add_library(madllama SHARED madllama.cpp)
    target_compile_options(madllama PRIVATE -Wno-deprecated-declarations)
    target_link_libraries(madllama llama ggml ggml-base android log)
else()
    add_library(madllama SHARED madllama_stub.cpp)
    target_link_libraries(madllama log)
endif()
