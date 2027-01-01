cmake_minimum_required(VERSION 3.22.1)
project("droidspace_native")

add_library(
    droidspace_native
    SHARED
    sandbox_io.cpp
)

# Force 16 KB ELF LOAD segment alignment (mandatory for Android 15-17)
target_link_options(
    droidspace_native
    PRIVATE
    "-Wl,-z,max-page-size=16384"
    "-Wl,-z,common-page-size=16384"
)

find_library(log-lib log)
target_link_libraries(droidspace_native ${log-lib})
