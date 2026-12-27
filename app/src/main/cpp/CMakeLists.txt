cmake_minimum_required(VERSION 3.22.1)
project(engine_sound LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

# 48 kHz output, 96 kHz simulation. Override with -DFO_OUTPUT_RATE=24000 if a phone cannot keep up.
if(NOT DEFINED FO_OUTPUT_RATE)
    set(FO_OUTPUT_RATE 48000)
endif()

add_library(engine_sound SHARED
    engine_core.cpp
    oboe_player.cpp
    oboe_stream.cpp
    jni_bridge.cpp
)

target_include_directories(engine_sound PRIVATE ${CMAKE_CURRENT_SOURCE_DIR})
target_compile_definitions(engine_sound PRIVATE FO_OUTPUT_RATE=${FO_OUTPUT_RATE})
target_compile_options(engine_sound PRIVATE -O2 -Wall -Wextra -Wno-unused-parameter)

find_package(oboe REQUIRED CONFIG)
target_link_libraries(engine_sound oboe::oboe log android)
