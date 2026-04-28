cmake_minimum_required(VERSION 3.22.1)
project(opus-jni C)

# ── Build libopus from local source (pre-downloaded) ────────────
set(OPUS_INSTALL_PKG_CONFIG_MODULE OFF CACHE BOOL "" FORCE)
set(OPUS_INSTALL_CMAKE_CONFIG_MODULE OFF CACHE BOOL "" FORCE)

# Disable x86 SIMD for ARM cross-compilation
set(OPUS_X86_MAY_HAVE_SSE OFF CACHE BOOL "" FORCE)
set(OPUS_X86_MAY_HAVE_AVX OFF CACHE BOOL "" FORCE)
set(OPUS_DISABLE_INTRINSICS ON CACHE BOOL "" FORCE)

add_subdirectory(opus)

# ── JNI wrapper library ─────────────────────────────────────────
add_library(opus-jni SHARED opus_jni.c)
target_link_libraries(opus-jni PRIVATE opus log)
target_include_directories(opus-jni PRIVATE ${CMAKE_CURRENT_SOURCE_DIR}/opus/include)
