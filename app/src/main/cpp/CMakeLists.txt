cmake_minimum_required(VERSION 3.22.1)
project("neurofocus_native" LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

add_library(
    neurofocus_native
    SHARED
    native-lib.cpp
    signal_engine.cpp
)

find_library(
    log-lib
    log
)

target_link_libraries(
    neurofocus_native
    ${log-lib}
)
