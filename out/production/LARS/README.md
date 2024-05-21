# LoongArch Assembler and Runtime Simulator

## 1. 项目介绍

LoongArch Assembler and Runtime Simulator(下面简称LARS)，是支持LoongArch 32精简指令集的汇编程序模拟器。实现汇编程序的编写、编译、运行、调试等功能，并且提供了诸多如数据通路模拟、分支记录等拓展功能，以供LoongArch汇编语言的学习。

更多项目介绍请于[项目文档][.\README\README.md]中进行查询。

[.\README\README.md]: .\README\README.md



## 2. 安装和使用说明

### 2.1 安装步骤

#### 2.1.1 运行环境安装

本项目代码基于Java语言编写，项目的编译和运行依赖于Java的外部库。以下是项目JDK外部库依赖需求：

```JAVA
Oracle OpenJDK version 21.0.2
```

JDK下载路径:(https://www.oracle.com/cn/java/technologies/downloads/#jdk17-windows)

JDK配置方法:(https://blog.csdn.net/weixin_52070377/article/details/133829439)

#### 2.1.2 项目克隆

本项目在Gitlab上的远程路径为:

```
https://gitlab.eduxiji.net/T202410287992756/project2210132-236065.git
```

### 2.2 使用说明

#### 2.2.1 Jar包运行

本项目已提前打包好Jar包，在项目根目录下打开[Lars.jar][.\Lars.jar]文件即可直接打开运行文件。

[.\Lars.jar]: .\Lars.jar

#### 2.2.2 编译器运行

也可以通过编译器打开项目根目录下的[Lars.java](.\Lars.java)文件，对该类文件进行编译运行以进行使用。

[.\Lars.java]: .\Lars.java

## 3.项目示例和代码片段

### 3.1 使用示例

下面演示利用LARS编写和执行一个基于LoongArch32精简指令集的斐波那契数列汇编程序。