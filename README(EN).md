# **LoongArch Assembler and Runtime Simulator**

Language [Chinese(中文)][README.md]|English(英文)

## 1. Introduce

The LoongArch Assembler and Runtime Simulator (hereinafter referred to as LARS) is an assembler simulator that supports the LoongArch 32-bit instruction set. It facilitates the writing, compiling, running, and debugging of assembly programs. It's developed based on the architecture inherited from MIPS Assembler and Runtime Simulator(MARS). Additionally, it offers a variety of extended features such as data path simulation and branch recording, which are beneficial for programing.

## 2. Feature

- Based on LoongArch 32-bit instruction set(only for integer instruction set).
- Supports several system call functions of MARS.
- Supports commonly used pseudo-instructions of LoongArch 32-bit.
- Supports certain exception handling mechanisms related to the LoongArch architecture.
- Offers a variety of extended features such as data path simulation and branch recording.

## 3. Download and Install

LARS is written in Java,so you need at least Java 8 environment to run it.

If you have already configured the Java environment, LARS is distributed as an executable jar. which you can directly download and open to run the project.

Alternatively, if you wish to make your own jar and/or modify the code, you should clone the repo with `git clone https://gitlab.eduxiji.net/T202410287992756/project2210132-236065.git`. 

## 4. Program Running Example

![p1](docs/picture/show.gif)

[README.md]: README.md