# **LoongArch汇编教学系统设计文档**

## 1. 目标描述

* **架构适配：** 实现对LoongArch架构的支持，使其能够模拟和执行LoongArch汇编语言程序。满足教育领域对LoongArch架构学习过程中的实践需求。
* **指令集实现：** 实现LoongArch指令集的核心基础指令，覆盖了教学的需要，便于用户用此平台编写和执行基础的汇编程序。
* **交互式开发体验：** 确保LoongArch架构下的Lars能够提供与原有MARS近似或更好的交互式开发体验。这包括代码编辑、调试、性能分析和即时反馈等功能。
* **教学适用性：** 考虑到在教育领域的广泛应用，LARS中对LoongArch支持应该易于理解和使用，以适应不同层次的教学需求。提供相应的教学资源和示例代码，帮助学生更好地学习和掌握LoongArch架构。
* **代码可移植性：** 开发LoongArch支持时考虑代码的可移植性，使MIPS汇编代码迁移到LoongArch的程序转换时尽可能简单，降低学习曲线和迁移成本。
* **文档和指南：** 提供全面的文档和使用指南，详细描述如何在LARS中使用LoongArch架构，包括快速入门、API参考和常见问题解答等。

## 2. 比赛题目分析和相关资料调研

### 2.1 比赛题目分析

​		本次比赛的目标是为Mars增添对LoongArch架构的支持，并实现部分或全部LoongArch指令集，以支持Mars的大部分特性。

### 2.2 相关资料调研

* > 《CPU 设计实战：LoongArch 版》[^1]教材结合 LoongArch 指令集，从计算机系统的角度阐述了汇编语言的理解和应用以及描述了计算机系统的组成及硬、软件的关系。
  >
* > 龙芯开源社区[^2]和相关Gitee项目为开发者提供了交流和合作的平台，促进了LoongArch生态的健康发展。
  >
* > LoongArch指令集具有RISC特征，采用定长指令和规整的编码格式，融合了MIPS和RISC-V的优点。
  >
* > 为实现LoongArch支持，开发者可以参考LoongArch指令集手册，了解指令集的详细信息和使用方法。
  >

## 3. 系统框架设计

### 3.1 设计逻辑框架

<div align="center">
    <figure>
        <img src="./picture/架构图.jpg" alt="Lars设计逻辑框架" />
        <figcaption>
            <p>
               	 图1.Lars设计逻辑框架
            </p>
        </figcaption>
    </figure>
</div>

Lars基于Mars的开发逻辑框架，主要分为五大部分：

- 编译层：对.asm源文件代码进行解析编译，生成程序相关的LoongArch32精简指令集机器码，组装程序，进行模拟。
- LoongArch32硬件模拟系统层：对LoongArch32精简指令集相关的硬件系统进行模拟，实现相关的寄存器，内存以及指令集。为运行和编译的模拟提供相应的硬件模拟基础。
- 指令运行模拟层：组装程序完成后，将根据指令的相应实现方法进行模拟实现。并且相应相关的中断异常处理。
- 前端显示层：将相关的信息显示到前端，便于用户使用。
- 拓展工具层：监视当前程序运行，实现相关的拓展工具。

### 3.2 设计开发框架

​		Lars使用java.swing的图形库进行设计，依据该图形库，Lars的开发框架为**MVC（Model View Controller）**设计框架，即将Lars主要分成模型，视图，控制器三部分进行开发。



<div align="center">
    <figure>
        <img src="./picture/MVC.png" alt="描述文字" />
        <figcaption>
            <p>
               	 图2. MVC框架图
            </p>
        </figcaption>
    </figure>
</div>




### 3.3 设计物理框架


Lars作为本地运行的汇编模拟器，只涉及到用户本身的计算机。

## 4. 开发计划

### 4.1 需求分析和设计阶段

- 将支持MIPS的汇编模拟器Mars进行底层代码的修改，改成支持LoongArch32位精简指令集的Lars汇编模拟器。


- 对Mars的部分如数据通路模拟，分支跳转记录等拓展工具进行修改，将其修改成支持LoongArch32位精简指令集的拓展工具。


- 结合LoongArch32位精简指令集，修改Mars的帮助文档，注释等，便于其对LoongArch的汇编教学。


### 4.2 核心功能开发阶段

#### 4.2.1 环境搭建

##### 4.2.1.1 JDK版本

```
java version "20.0.1" 2023-04-18
Java(TM) SE Runtime Environment (build 20.0.1+9-29)
Java HotSpot(TM) 64-Bit Server VM (build 20.0.1+9-29, mixed mode, sharing)
```

##### 4.2.1.2 IDE环境

```
IntelliJ IDEA 2023.1.3
```

#### 4.2.2 LoongArch32精简指令集支持

##### 4.2.2.1 指令格式

​		指令集的格式根据LoongArch32精简指令集文档信息进行实现，分为9种典型的指令集格式，但对部分指令格式与典型的指令集格式有所不同，所以在编码的过程中，为其增加额外的指令格式符。

<div align="center">
    <figure>
        <img src="./picture/9种典型指令格式.jpg" alt="龙芯架构32位精简版经典指令编码格式" />
        <figcaption>
            <p>
               	 图3. 龙芯架构32位精简版经典指令编码格式示意图
            </p>
        </figcaption>
    </figure>
</div>


开发过程中的指令格式代码实现：

```java
    public static final BasicInstructionFormat TWO_R_TYPE = new BasicInstructionFormat();
    public static final BasicInstructionFormat THREE_R_TYPE= new BasicInstructionFormat();
    public static final BasicInstructionFormat FOUR_R_TYPE= new BasicInstructionFormat();

    public static final BasicInstructionFormat TWO_R_I8_TYPE= new BasicInstructionFormat();
    public static final BasicInstructionFormat TWO_R_I12_TYPE= new BasicInstructionFormat();
    public static final BasicInstructionFormat TWO_R_I14_TYPE= new BasicInstructionFormat();
    public static final BasicInstructionFormat TWO_R_I16_TYPE= new BasicInstructionFormat();

    public static final BasicInstructionFormat TWO_R_I16_BRANCH_TYPE= new BasicInstructionFormat();
    public static final BasicInstructionFormat JUMP_TYPE= new BasicInstructionFormat();

    public static final BasicInstructionFormat ONE_R_I21_TYPE= new BasicInstructionFormat();
    public static final BasicInstructionFormat ONE_R_I20_TYPE= new BasicInstructionFormat();
    public static final BasicInstructionFormat I26_TYPE= new BasicInstructionFormat();
    public static final BasicInstructionFormat SYSCALL= new BasicInstructionFormat();
```

##### 4.2.2.2 指令语句

​		对于不同的指令集语句，Lars实现了对其：样例描述、机器码、语句作用、语句格式等性质的描述。

##### 4.2.2.3 指令模拟

​		在编译的过程中，编译器会对文本进行拆分，区分.text域的指令和.data域的变量。然后对指令语句进行拆分，对语句的变量，编译器助记符等进行具体意义的转述，将其转换为初步的汇编语句，然后再对初步的汇编语句转换为二进制机器码，最后进行程序的组装和执行。

​		在指令的模拟过程中，单个指令在编写时就赋予了其功能的模拟过程，例如下图所示的指令	$add.w $
```java
            new BasicInstruction("add.w $t1,$t2,$t3",//指令语句描述
                  "Addition without overflow : set $t1 to ($t2 add  $t3) no overflow",//指令功能描述
                  BasicInstructionFormat.THREE_R_TYPE,//指令格式
                  "00000000000100000 ccccc bbbbb aaaaa",//机器码格式
                  new SimulationCode() {//模拟实现
                     public void simulate(ProgramStatement statement) throws ProcessingException {
                        int[] operands = statement.getOperands();
                        int t2 = RegisterFile.getValue(operands[2]);
                        int t1 = RegisterFile.getValue(operands[1]);
                        int sum = t1 + t2;
                        RegisterFile.updateRegister(operands[0], sum);
                     }
                  })
```

其获取原指令中的rk,rj中的值，然后将rk,rj中的值求和用以更新rd的值。实现了3R求和操作指令。

##### 4.2.2.4 伪指令实现

​		基于Mars对MIPS的伪指令实现，Lars为了便于程序的开发和LoongArch汇编的教学，也对Lars添加了对伪指令的支持。

Lars的伪指令的具体实现方式是：

1.在编译阶段识别伪指令

2.对伪指令的操作进行实际指令集指令的拆分

3.实现拆分后的指令集指令以实现伪指令


Lars实现了部分汇编程序编写过程中常用的一些伪指令，如

**la**(Load Address)	**li**(Load Immediate)	**move**(Move value of  register 1 to register 2)

**nop**(null instruction)	**jirl**(Return the function call) ...

其中部分伪指令来自于LoongArch官方文档

官方文档所提供的伪指令：

<div align="center">
    <figure>
        <img src="./picture/伪指令.png" alt="伪指令" />
        <figcaption>
            <p>
               	 图4. 龙芯架构32位部分伪指令示意图
            </p>
        </figcaption>
    </figure>
</div>

并且提供了其他更便于汇编程序编写的伪指令，如la作为快速读取地址的指令。

#### 4.2.3 中断和例外

##### 4.2.3.1 控制状态寄存器(CSR)

​		由于LARS是软件层面的应用，所以只对汇编程序中可能出现的中断和例外进行处理。因此只选择三个CSR进行中断和例外的处理。

###### 4.2.3.1.1 CSR.ESTAT

​		记录进入中断和异常后的状态，利用Ecode和EsubCode记录中断和例外的类型。

<table border="1">
     <caption>表1.控制状态寄存器ESTAT码域作用表</caption>
    <tr>
        <th>位</th>
        <th>名字</th>
        <th>读写</th>
        <th>描述</th>
    </tr>
    <tr>
        <td>1:0</td>
        <td>IS[1:0]</td>
        <td>RW</td>
        <td>
            两个软件中断的状态位。比特0和1分别对应SWI0和 SWI1。</br>
			软件中断的设置也是通过这两位完成，软件写1置中断写0清中断。
    	</td>
    </tr>
        <tr>
        <td>9:2</td>
        <td>IS[9:2]</td>
        <td>R</td>
            <td>8个硬中断(HWI0~HWI7)的中断状态位。高电平有效。</br>在线中断模式下,硬件仅是逐拍采样各个中断源并将其状态记录与此。</br>此时对于所有中断须为电平中断的要求，是由中断源负责保证，并不在此处维护。</td>
    </tr>
        <tr>
        <td>10</td>
        <td>0</td>
        <td>R0</td>
        <td>保留域。读返回 0，且软件不允许改变其值。</td>
    </tr>
        <tr>
        <td>11</td>
        <td>IS[11]</td>
        <td>R</td>
        <td>定时器中断(TI)的中断状态位。高电平有效。在线中断模式下，硬件仅是逐拍采样各个中断源并将其状态记录与此。此时对于所有中断须为电平中断的要求，是由中断源负责保证，并不在此处维护。</td>
    </tr>
        <tr>
        <td>12</td>
        <td>IS[12]</td>
        <td>R</td>
        <td>核间中断(IPI)的中断状态位。高电平有效。在线中断模式下，硬件仅是逐拍采样各个中断源并将其状态记录与此。此时对于所有中断须为电平中断的要求，是由中断源负责保证，并不在此处维护。</td>
    </tr>
        <tr>
        <td>15:13</td>
        <td>0</td>
        <td>R0</td>
        <td>保留域。读返回0，且软件不允许改变其值。</td>
    </tr>
    </tr>
        <tr>
        <td>21:16</td>
        <td>Ecode</td>
        <td>R</td>
        <td>例外类型一级编码。触发例外时，硬件会根据例外类型将表7-7中Ecode 栏定义的数值写入该域。</td>
    </tr>
    </tr>
        <tr>
        <td>30:22</td>
        <td>EsubCode</td>
        <td>R</td>
        <td>例外类型二级编码。触发例外时，硬件会根据例外类型将表7-7中EsubCode 栏定义的数值写入该域。</td>
    </tr>
    </tr>
        <tr>
        <td>31</td>
        <td>0</td>
        <td>R0</td>
        <td>保留域。读返回 0，且软件不允许改变其值。</td>
    </tr>
</table>



<table border="1">
     <caption>表2.例外类型表</caption>
    <tr>
        <th>Ecode</th>
        <th>EsubCode</th>
        <th>例外代号</th>
        <th>例外类型</th>
    </tr>
    <tr>
        <td>0x0</td>
        <td>0</td>
        <td>INT</td>
        <td>中断。</td>
    </tr>
    <tr>
        <td>0x1</td>
        <td>0</td>
        <td>PIL</td>
        <td>load 操作页无效例外</td>
    </tr>
        <tr>
        <td>0x2</td>
        <td>0</td>
        <td>PIS</td>
        <td>store 操作页无效例外</td>
    </tr>
        <tr>
        <td>0x3</td>
        <td>0</td>
        <td>PIF</td>
        <td>取指操作页无效例外</td>
    </tr>
        <tr>
        <td>0x4</td>
        <td>0</td>
        <td>PME</td>
        <td>页修改例外</td>
    </tr>
    <tr>
        <td>0x7</td>
        <td>0</td>
        <td>PPI</td>
        <td>页特权等级不合规例外</td>
    </tr>
    <tr>
        <td rowspan="2">0x8</td>
        <td>0</td>
        <td>ADEF</td>
        <td>取指地址错例外</td>
    </tr>
        <tr>
        <td>1</td>
        <td>ADEM</td>
        <td>访存指令地址错例外</td>
    </tr>
        <tr>
        <td>0x9</td>
        <td>0</td>
        <td>ALE</td>
        <td>地址非对齐例外</td>
    </tr>
        <tr>
        <td>0xB</td>
        <td>0</td>
        <td>SYS</td>
        <td>系统调用例外</td>
    </tr>
        <tr>
        <td>0xC</td>
        <td>0</td>
        <td>BRK</td>
        <td>断点例外</td>
    </tr> 
        <tr>
        <td>0xD</td>
        <td>0</td>
        <td>INE</td>
        <td>指令不存在例外</td>
    </tr>
        <tr>
        <td>0xE</td>
        <td>0</td>
        <td>IPE</td>
        <td>指令特权等级错例外</td>
    </tr>    
        <tr>
        <td>0xF</td>
        <td>0</td>
        <td>FPD</td>
        <td>浮点指令未使能例外</td>
    </tr>
        <tr>
        <td>0x12</td>
        <td>0</td>
        <td>FPE</td>
        <td>基础浮点指令例外</td>
    </tr> 
        <tr>
        <td>0x1A-0x3E</td>
        <td></td>
        <td></td>
        <td>保留编码</td>
    </tr>
        <tr>
        <td>0x3F</td>
        <td>0</td>
        <td>TLBR</td>
        <td>TLB 重填例外</td>
    </tr>  
</table>



###### 4.2.3.1.2 CSR.ERA

​		在发生例外后，将发生的指令PC记录到CSR.ERA。

<table border="1">
     <caption>表3.例外返回地址寄存器码域定义表</caption>
    <tr>
        <th>位</th>
        <th>名字</th>
        <th>读写</th>
        <th>描述</th>
    </tr>
    <tr>
        <td>GRLEN-1:0</td>
        <td>PC</td>
        <td>RW</td>
        <td>触发例外时，硬件会将触发例外的指令的PC记录到这里。</td>
    </tr>
</table>


###### 4.2.3.1.3 CSR.BADV

​		在与地址相关的中断发生后，将错误的地址位置放入CSR.BADV寄存器。

出错虚地址寄存器定义

<table border="1">
     <caption>表4.虚地址寄存器码域定义表</caption>
    <tr>
        <th>位</th>
        <th>名字</th>
        <th>读写</th>
        <th>描述</th>
    </tr>
    <tr>
        <td>GRLEN-1:0</td>
        <td>VAddr</td>
        <td>RW</td>
        <td>当触发TLB重填例外和地址错误相关例外时，硬件将出错的虚地址记录于此。</td>
    </tr>
</table>



##### 4.2.3.2 浮点例外和中断

###### 4.2.3.2.1 浮点控制状态寄存器(FCSR)

​		对于浮点指令，其存在一套特有的控制状态寄存器，用以控制浮点指令操作中关于浮点例外的处理。

​		根据LoongArch32的指令集手册，可以得知浮点例外有以下五种。

<table border="1">
     <caption>表5.浮点例外类型表</caption>
    <tr>
        <th>例外名称</th>
    </tr>
    <tr>
        <td>不精确/Inexact</td>
    </tr>
    <tr>
        <td>下溢/Underflow</td>
    </tr>
    <tr>
        <td>上溢/Overflow</td>
    </tr>
    <tr>
        <td>除零/Division by Zero</td>
    </tr>
     <tr>
        <td>非法操作/Invalid Operation</td>
    </tr>
</table>

​		浮点状态寄存器是用于存放浮点例外相关的信息的寄存器，其中包含了如下的码段以表示相应的信息。

<table border="1">
     <caption>表6.浮点控制状态寄存器码域定义表</caption>
    <tr>
        <th>位</th>
        <th>名字</th>
        <th>读写</th>
        <th>描述</th>
    </tr>
    <tr>
        <td>4:0</td>
        <td>Enables</td>
        <td>RW</td>
        <td>浮点操作 VZOUI例外各自允许触发例外陷入的使能位。</br>
比特4对应 V，比特3对应 2,比特2对应 0，比特1对应 U，比特0对应 I。</td>
    </tr>
    <tr>
        <td>7:5</td>
        <td>0</td>
        <td>R0</td>
        <td>保留域。读返回 0，且软件不允许改变其值。</td>
    </tr>
    <tr>
        <td>9:8</td>
        <td>RM</td>
        <td>RW</td>
        <td>舍入模式控制。其包含4个合法值，各自含义如下:</br>
0:RNE，对应IEEE754-2008 中的roundTiesToEven;</br>
1:RZ，对应IEEE 754-2008 中的roundTowardZero;</br>
2:RP，对应IEEE754-2008 中的roundTowardsPositive;</br>
3:RM，对应IEEE754-2008中的roundTowardsNegative.</td>
    </tr>
    <tr>
        <td>15:10</td>
        <td>0</td>
        <td>R0</td>
        <td>保留域。读返回0，且软件不允许改变其值。</td>
    </tr>
    <tr>
        <td>20:16</td>
        <td>Flags</td>
        <td>RW</td>
        <td>自上次 Flags 域被软件清空后，各类产生但未陷入的浮点操作 VZOUI例外的累计情况。</br>比特 20 对应 V,比特 19 对应 Z,比特 18 对应 O，比特 17 对应 U，比特 16 对应 I。</td>
    </tr>
    <tr>
        <td>23:21</td>
        <td>0</td>
        <td>R0</td>
        <td>保留域。读返回 0，且软件不允许改变其值。</td>
    </tr>
    <tr>
        <td>28:24</td>
        <td>Cause</td>
        <td>RW</td>
        <td>最近一次浮点操作所产生的 VZOUI例外的情况。</br>
比特 28 对应 V，比特 27 对应 Z,比特 26 对应 O、比特 25 对应 U、比特 24对应 I。</td>
    </tr>
    <tr>
        <td>31:29</td>
        <td>0</td>
        <td>R0</td>
        <td>保留域。读返回 0，且软件不允许改变其值。</td>
    </tr>
</table>

<table border="1">
     <caption>表7.浮点控制状态寄存器码域定义表</caption>
    <tr>
        <th>FCSR名称</th>
        <th>FCSR作用</th>
    </tr>
    <tr>
        <td>FCSR1</td>
        <td>FCSR0中Enables域的别名。其位置与FCSR0中一致。</td>
    </tr>
        <tr>
        <td>FCSR2</td>
        <td>FCSR0中Cause和Flags域的别名。各个域的位置与FCSR0中一致。</td>
    </tr>
        <tr>
        <td>FCSR3</td>
        <td>FCSR0中RM域的别名。其位置与FCSR0中一致。</td>
    </tr>
</table>

​		因此，在捕获到相应的浮点例外后，FCSR的相应码域会进行对应的更新和修改。

​		在代码实现中，FCSR0是作为只读寄存器，在更新的时候，对FCSR1到FCSR3的更新会同步更新FCSR0；在读取的时候，只对FCSR0进行相应码域的读取。下面是更新寄存器的主要代码实现。

```java
 switch (registers[i].getName()) {
                    case "FCSR1" ->
                        //Enables域 更新FSR0的Enable域
                            updateRegister(FCSR0, ((getValue(FCSR0) & 0xFFFFFFF0)) + val & 0x0000000F);
                    case "FCSR2" -> {
                        int Flags = val & 0x001F0000;
                        int Cause = val & 0x1F000000;
                        updateRegister(FCSR0, (getValue(FCSR0)  & 0xE0E0FFFF) + Flags + Cause);
                    }
                    //0001 1111 0001 1111 0000 0000 0000 0000
                    case "FCSR3" ->
                            updateRegister(FCSR0, (getValue(FCSR0) & 0xFFFFFCFF) + val & 0x00000300);
                }
```

###### 4.2.3.2.2 浮点例外捕获

​		浮点例外的处理依赖于浮点例外的捕获，Lars中对每一条指令都实现了对应的浮点例外捕获。

以下将以fadd.s指令作为例子进行讲述。

```java
instructionList.add(
               new BasicInstruction("fadd.s $f0,$f1,$f3",
                       "Floating point addition single precision : Set $f0 to single-precision floating point value of $f1 plus $f3",
                       BasicInstructionFormat.THREE_R_TYPE,
                       "00000001000000001 ccccc bbbbb aaaaa",
                       new SimulationCode()
                       {
                           public void simulate(ProgramStatement statement) throws ProcessingException
                           {
                               //operands
                               int[] operands = statement.getOperands();
                               //exception
                               ArrayList<Integer> exception = new ArrayList<>();
                               float src1=Float.intBitsToFloat(Coprocessor1.get32bitValue(operands[1]));
                               float src2=Float.intBitsToFloat(Coprocessor1.get32bitValue(operands[2]));
                               Quadruple operator1=new Quadruple(src1);
                               Quadruple operator2=new Quadruple(src2);
                               //非法操作异常
                               if(FloatingException.isSNaN(src1)||FloatingException.isSNaN(src2)
                                       ||(src1==Float.NEGATIVE_INFINITY&&src2==Float.POSITIVE_INFINITY)
                                       ||(src2==Float.NEGATIVE_INFINITY&&src1==Float.POSITIVE_INFINITY)){

                                    exception.add(FloatingException.INVALID_OPERATION);
                               }
                               //进行运算
                               operator2.add(operator1);
                               //运算后舍入
                               float result=FloatingException.getRoundOffResultFloat(operator2);
                               //获取异常
                               //第一个参数是 舍入结果 result
                               //第二个参数是 未舍入的中间结果 operator2
                               exception.addAll(FloatingException.getExceptionList(new Quadruple(result),operator2));
                               //送入异常判断
                               int ex=FloatingException.isFloatingTrapIn(exception);
                               if(ex!=-1){
                                   throw new ProcessingException(statement,FloatingException.getExceptionMessage(ex),ex,(Coprocessor0.getValue(Coprocessor0.FCSR3)&0x0000_0300)>>8);
                               }
                               //判断是否有Nan的存在 选择最优先的Nan作为结果
                               if(FloatingException.isContainQNaN(src1,src2)){
                                  result=FloatingException.getPriorityQNaN(src1,src2);
                               }

                               Coprocessor1.updateRegisterFloat(operands[0], Float.floatToIntBits(result));
                           }
                       }));
```

​		在fadd.s指令中，其分别对**非法操作、不精确、下溢出、上溢出**四种例外进行了检测。

​		对于非法操作，该指令只需要检测是否存在发信非数和(-inf,+inf)的运算；

​		对于另外三种和运算精确度和舍入结果有关的例外，Lars中都依照一个高精度运算后舍入，利用舍入结果和高精度运算后的结果进行判断来捕获例外。

​		在fadd.s指令中，首先将源操作数src1和src2高精度化，将其转换为一个以128位表示的浮点数类Quadruple(注：此Java类为第三方开源类，遵循Apache 2.0开源协议，具体开源信息在Readme文档已说明)，其中这个浮点数有三个字段，即：

<table border="1">
     <caption>表8.Quadruple码域作为IEEE754标准定义</caption>
    <tr>
        <th>码段</th>
        <th>定义</th>
    </tr>
    <tr>
        <td>127</td>
        <td>符号位</td>
    </tr>
        <tr>
        <td>126:112</td>
        <td>指数域</td>
    </tr>
        <tr>
        <td>111:0</td>
        <td>尾数域</td>
    </tr>
</table>


​		然后，将src1和src2的高精度化后的数字进行高精度的运算，在运算结束后，得到一个高精度的中间结果**intermediateResult**。

​		利用此高精度的中间结果进行舍入，得到舍入结果**result**。

​		再将这两个结果进行比较，得到**不精确例外**的捕获结果；然后判断舍入结果是否上溢或下溢，得到**上溢例外**和**下溢例外**的捕获结果。

​		最后，根据Nan优先级判断是否存在Nan，进行Nan的选择，最终得到运算结果。

###### 4.2.3.2.3 浮点例外处理

​		对于浮点例外，其有两种处理方式，一种是该例外使能的处理，另一种是该例外不使能的处理。

​		在例外捕获完成后，将捕获到的例外序列进行判断，若其中存在使能的例外，即将程序陷入中断，停止程序运行。

​		存在不使能的例外，则按照LoongArch32手册的相应规则进行舍入，将对应的缺省结果写入浮点寄存器。

<table border="1">
     <caption>表9.浮点控制状态寄存器码域定义表</caption>
    <tr>
        <th style="width:10%">域</th>
        <th style="width:15%">描述</th>
        <th style="width:15%">舍入模式</th>
        <th>缺省结果</th>
    </tr>
    <tr>
        <td>I</td>
        <td>非精确</td>
        <td>任何模式</td>
        <td>舍入后的结果或上溢出后的结果</td>
    </tr>
    <tr>
        <td rowspan="4">U</td>
        <td rowspan="4">下溢</td>
        <td>RNE</td>
        <td>舍入后的结果，可能是0，subnormal，绝对值最小的normal数(单精度:±2<sup>-126</sup>，双精度:±2<sup>-1022</sup>)</td>
    </tr>
    <tr>
        <td>RZ</td>
        <td>舍入后的结果，可能是0，subnormal</td>
    </tr>
    <tr>
        <td>RP</td>
        <td>舍入后的结果，可能是0，subnormal，最小的正normal数(单精度:+2<sup>-126</sup>，双精度:+2<sup>-1022</sup>)</td>
    </tr>
    <tr>
        <td>RM</td>
        <td>舍入后的结果，可能是0，subnormal，最大的负normal数(单精度:-2<sup>-126</sup>，双精度:-2<sup>-1022</sup>)</td>
    </tr>
    <tr>
        <td rowspan="4">O</td>
        <td rowspan="4">上溢</td>
        <td>RNE</td>
        <td>根据中间结果的符号把结果置为+∞或-∞</td>
    </tr>
    <tr>
        <td>RZ</td>
        <td>根据中间结果的符号把结果置为最大数</td>
    </tr>
    <tr>
        <td>RP</td>
        <td>把负上溢修正为最小负数，把正上溢修正为+∞</td>
    </tr>
    <tr>
        <td>RM</td>
        <td>把正上溢修正为最大正数，把负上溢修正为-∞</td>
    </tr>
    <tr>
        <td>Z</td>
        <td>被0除</td>
        <td>任何模式</td>
        <td>提供一个相应的带符号的无穷大数</td>
    </tr>
    <tr>
        <td>V</td>
        <td>非法操作</td>
        <td>任何模式</td>
        <td>提供一个QNaN</td>
    </tr>
</table>


​    

​		Lars中利用代码实现了不同舍入模式的手动舍入方式，以确保舍入的精确。

​		以RNE舍入为例，Lars利用Java语言浮点数的舍入为RNE舍入的特性，直接利用相应的舍入函数进行舍入。

​		对于其他的舍入，Lars先进行去尾舍入，若是RZ舍入，则直接将去尾舍入作为结果；若为RP舍入，则向正数进位；RM舍入同理。

##### 4.2.3.3 中断例外前端显示

​		在中断和例外发生的时候，更新CSR的内容，并且显示。

<div align="center">
    <figure>
        <img src=./picture/ADEM.png alt="ADEM" />
        <figcaption>
            <p>
               	 图5.ADEM例外发生的CSR状态图
            </p>
        </figcaption>
    </figure>
</div>

​		同时在运行终端同时显示错误指令位置和中断类型。

<div align="center">
    <figure>
        <img src=./picture/ADEM-OI.png alt="ADEM-OI" />
        <figcaption>
            <p>
               	 图6.ADEM例外发生终端中断提示
            </p>
        </figcaption>
    </figure>
</div>

#### 4.2.4 用户界面开发

​		开发用户友好的界面，包括代码编辑器和模拟器控制面板。



### 4.3 调试和性能优化阶段

#### 4.3.1 调试

##### 4.3.1.1 单元调试


​		对Lars的程序最小可测单位进行单元的调试，对主要修改代码功能的函数方法和类定义进行分析调试，测试代码的鲁棒性和可行性。


##### 4.3.1.2 集成调试


​		在单元调试完成验收的基础上，对各单元的集成单位进行调试。将部分模块进行组合的测试，比如在Lars中，对指令集所相关的指令执行模拟，指令编译，指令编写等模块进行集成的测试，从而发现不同模块中是否存在接口的错误和冲突。


##### 4.3.1.3 系统调试


​		在集成调试完成验收的基础上，对各模块进行组合测试。在本项目中，主要分成前端和后端的系统测试：后端中主要测试汇编程序编译，执行，输出以及硬件的模拟过程代码的测试；前端中主要测试GUI的显示以及前后端接口的测试。

​		在该调试过程中，事先编写一定数量的LoongArch汇编程序进行系统的测试，在测试的过程中关注指令的执行情况，程序的运行状态，实时关注前后端是否有接口冲突和错误。


##### 4.3.1.4 用户验收调试


​		在所有代码测试完成的基础上，程序进行试运行，邀请一些学习汇编语言的学生和教师进行试用。在用户的验收反馈中获取程序在代码测试过程中未发现的问题，从而进行及时的修改和更正。



#### 4.3.2 性能优化

##### 4.3.2.1 代码优化


​		对程序进行代码层面的优化，减少不必要的运算，运用算法和数据结构以减少内存的分配和时间的占用。

​		比如在指令集的遍历中，可以事先对指令数组进行哈希化，在哈希表中查询指令，可以优化指令的编译速度。


##### 4.3.2.2 并发与并行


对程序进行并发和并行的优化


### 4.4  扩展功能开发阶段

​		扩展功能的开发基于Java的swing图形库，并且沿用了AbstractMarsToolAndApplication抽象类作为此类功能与用户编写的LoongArch汇编程序进行接口连接，监听程序执行，使拓展功能工具能够实时根据指令运行而进行相应功能的运行。

#### 4.4.1 BHT simulator

##### 功能分析
​		在程序执行的过程中，记录分支指令的执行，对每一条分支指令进行跳转目标和分支的次数、准确性的记录。
##### 实现
​		在汇编程序运行的过程中，利用指令集的格式判断当前指令是否属于分支指令，若是分支指令，则读取该指令的目标地址，并且记录跳转地址；进而判断跳转地址是否被占用，若未被占用，则跳转成功。
##### 调试

#### 4.4.2 Instruction counter

##### 功能分析
​		读取当前指令，根据指令的类型进行计数，并且计算指令在已执行指令中数目的占比，然后显示。
##### 实现
​		在汇编程序运行的过程中，利用指令集的格式判断当前指令属于何种指令，然后将对应的指令数目增加并显示。

#### 4.4.3 Instruction statistics

##### 功能分析
​		读取当前指令，根据指令所调用的硬件方式进行计数。
##### 实现
​		在汇编程序运行的过程中，根据当前指令所调用的主要器件进行分析，然后将对应的器件调用增加并显示。

#### 4.4.4 LoongArch X-ray

##### 功能分析
​		根据不同的指令的数据通路，实现指令数据通路的动画模拟；并且拆分指令机器码，显示指令的具体实现和编码。
##### 实现
1. 数据通路动画：
    		数据通路动画由以下部分组成：在xml中定义线段顶点；读取线段顶点的坐标和绘图颜色数据；根据线段顶点的坐标数据，绘制在背景图相应坐标绘制相应的线段。
     
    顶点的实现样例：
    
    ```xml
            <num_vertex>1</num_vertex>
            <name>*inst</name>
            <init>512</init>
            <end>470</end>
            <color_Itype>255#255#0</color_Itype>
            <color_Rtype>255#255#0</color_Rtype>
            <color_Jtype>255#255#0</color_Jtype>
            <color_LOADtype>255#255#0</color_LOADtype>
            <color_STOREtype>255#255#0</color_STOREtype>
            <color_ONE_R_I20_type>255#255#0</color_ONE_R_I20_type>
            <color_B>255#255#0</color_B>
            <color_BL>255#255#0</color_BL>
            <color_BRANCHtype>255#255#0</color_BRANCHtype>
            <other_axis>85</other_axis>
            <isMovingXaxis>false</isMovingXaxis>
            <target_vertex>2#3</target_vertex>
            <is_text>false</is_text>
    ```
    
    
    
2. 指令集拆分：
           指令集拆分由以下部分组成: 对指令集拆分成九种格式(Load,Store,Branch等);根据不同类型指令的机器码拆分成操作码段和立即数段或寄存器段等；根据相应的拆分，显示该码段所对应的具体含义(操作码、立即数、寄存器等)；并且翻译指令的具体实现作用。



## 5. 比赛过程中的重要进展

### 5.1 项目确立

​		在LoongArch架构的学习过程中，我们发现LoongArch指令集暂时没有一个方便用户教学学习，编写LA汇编程序的软件。对此，我们小组决定开发一个LoongArch 32汇编教学系统，用于高校日常的汇编教学。并且提供相应的拓展功能辅助教学和学习。

### 5.2 主要指令集的实现

​		经过几周的工作后，我们初步完成了指令集的编写。实现的指令集主要为算术运算指令、逻辑运算指令、移位运算指令、转移指令和存储读取指令。这些指令基本囊括我们日常教学中的指令。指令的实现通过Java代码编写。以下是部分指令实现代码：

```java
//I12指令addi.w实现
      instructionList.add(
            new BasicInstruction("addi.w $t1,$t2,-1000",
                  "Addition without overflow : set $t1 to ($t2 add  $t3) no overflow",
                  BasicInstructionFormat.TWO_R_I12_TYPE,
                  "0000001001 cccccccccccc bbbbb aaaaa",
                  new SimulationCode() {
                     public void simulate(ProgramStatement statement) throws ProcessingException {
                        int[] operands = statement.getOperands();
                        int t2 = operands[2];
                        int t1 = RegisterFile.getValue(operands[1]);
                        int sum = t1 + t2;
                        RegisterFile.updateRegister(operands[0], sum);
                     }
                  }));
```

```java
//Branch指令beq实现
 	instructionList.add(
            new BasicInstruction("beq $t1,$t2,label",
                  "Branch if equal : Branch to statement at label's address if $t1 and $t2 are equal",
                  BasicInstructionFormat.TWO_R_I16_BRANCH_TYPE,
                  "010110 cccccccccccccccc  aaaaa bbbbb",
                  new SimulationCode() {
                     public void simulate(ProgramStatement statement) throws ProcessingException {
                        int[] operands = statement.getOperands();

                        if (RegisterFile.getValue(operands[0]) == RegisterFile.getValue(operands[1])) {
                           processBranch(operands[2]);
                        }
                     }
                  }));
```

### 5.3 成功执行LoongArch程序

​		在基础指令集实现后，我们开始了对指令集的系统性测试，为此用LoongArch指令集编写了斐波那契数列和插入排序这两个小程序进行测试，并且成功在LARS上运行成功。

<div align="center">
    <figure>
        <img src=picture/show.gif alt="斐波那契数列程序实现示意图" />
        <figcaption>
            <p>
               	 图7.斐波那契数列程序实现示意图
            </p>
        </figcaption>
    </figure>
</div>

### 5.4 伪指令实现

​		在完成指令集的编写之后，我们打算更进一步。众所周知，汇编指令记忆起来是有一定困难的，并且汇编指令偏向底层，往往一个简单的功能就需要数条指令来编写实现，这大大提高了LoongArch 32汇编程序的编写难度，不利于汇编的开发学习。所以，我们沿袭MARS伪指令的做法，对LARS也提供了伪指令的支持，用户可以根据自身需要来打开或关闭伪指令支持。通过伪指令，我们可以很方便的记忆指令，实现同一功能，需要的汇编代码行数也大大减少，是程序编写更加的便捷。

### 5.5 扩展功能实现

​		为了让LARS作为教学工具能更加方便地提供教学和学习，我们对LARS的拓展功能进行了开发。实现了诸如分支记录，指令统计，浮点机器码转换，内存访问可视化，以及数据通路展示等多项拓展功能。[数据通路展示 6.4.2节](#6.4.2 LoongArch X-ray)

### 5.6 README和项目文档编写

​		经过许久的开发后，LARS的功能和操作逐渐完善。为了帮助用户快速上手，了解LARS的功能，我们开始了README的编写，并且编写了更详细的项目文档来介绍LARS的功能。



## 6. 系统测试情况

### 6.1.指令集测试

#### 6.1.1 算术运算测试

```LoongArch
addi.w $a0,$a0,2047  #a0 = 0x000007ff = 2047
addi.w $a1,$a1,-2048 #a1 = 0xfffff800 
add.w $a2,$a1,$a0    #a2 = 0xffffffff 
addi.w $a3,$a3,2046  #a3 = 0x000007fe = 2046
sub.w $a4,$a0,$a3    #a4 = 0x00000001 = 2047 - 2046 = 1
mul.w $a5,$a0,$a4    #a5 = 0x000007ff = 2047 * 1 = 2047
addi.w $a6,$a6,1023  #a6 = 0x000003ff = 1023
div.w $a7,$a3,$a6    #a7 = 0x00000002 = 2046 / 1023 = 2
```
#### 6.1.2 逻辑运算测试

```LoongArch
#首先设置$a0 = 0x0000f0f0
#首先设置$a1 = 0x00f00ff0
and $a2,$a0,$a1     #a2 = a0 and a1 = 0x000000f0
or $a3,$a0,$a1      #a3 = a0 or a1 = 0x00f0fff0
nor $a4,$a2,$a3     #a2 = a0 nor a1 = 0xff0f000f
xor $a5,$a0,$a1     #a2 = a0 xor a1 = 0x00f0ff00
andi $a6,$a0,2047   #a2 = a0 and 0x000007ff = 0x000000f0
ori $a7,$a0,2047    #a2 = a0 or 0x000007ff = 0x0000f7ff
```
#### 6.1.3 移位运算测试

```LoongArch
addi.w $t0,$t0,2047    #设置t0的初值t0 = 0x000007ff
addi.w $a0,$a0,3       #设置偏移量a0 = 3
sll.w $t1,$t0,$a0      #逻辑左移3位，得t1 = 0x00003ff8
srl.w $t2,$t1,$a0      #逻辑右移3位，得t2 = 0x000007ff
sra.w $t3,$t0,$a0      #算术右移3位，得t1 = 0x000000ff

slli.w $t4,$t0,3       #逻辑左移3位，得t1 = 0x00003ff8
srli.w $t5,$t4,3       #逻辑右移3位，得t2 = 0x000007ff
srai.w $t6,$t0,3       #算术右移3位，得t1 = 0x000000ff
```
#### 6.1.4 无条件跳转测试

```
.text 
addi.w $t0,$t0,1   #设置t0的初值t0 = 1
addi.w $t1,$t1,1   #设置t1的初值t1 = 1
b part1            #跳转到part1

part3:
	addi.w $t0,$t0,3    #t0 = t0 + 3 = 5
	b exit1             #跳转到exit1

part2:
	addi.w $t1,$t1,2    #t1 = t1 + 2 = 3
	jirl $t2,$ra,0      #返回part1  

part1:
	addi.w $t0,$t0,1    #t0 = t0 + 1 = 2
	bl part2
	addi.w $t0,$t0,1    #t0 = t0 + 1 = 3
	addi.w $t0,$t0,1    #t0 = t0 + 1 = 4
exit1:

```
#### 6.1.5 有条件跳转测试

```
.text 
addi.w $t0,$t0,1   #设置t0的初值t0 = 1
addi.w $t1,$t1,1   #设置t1的初值t1 = 1
beq $t0,$t1,part1  #t0和t1相等就跳转到part1

part3:
	addi.w $t0,$t0,3    #t0 = t0 + 3 = 5
	bne $t0,$t1,exit1   #t0和t1不相等就跳转到exit1

part1:
	addi.w $t0,$t0,1    #t0 = t0 + 1 = 2
	bge $t0,$t1,part2   #如果t0大于t1就跳转到part2

part2:
	addi.w $t1,$t1,2    #t1 = t1 + 2 = 3
	blt $t0,$t1,part3   #如果t0小于t1就跳转到part3

exit1:

```
#### 6.1.6 存储和读取测试

```
.data 
	arrays:          #定义一个数组arrays[2]
	.word 0:2

.text
	la $a0,arrays     #将数组的地址加载到a0
	addi.w $t0,$t0,1  #设置t0的初值t0 = 1
	addi.w $t1,$t1,2  #设置t1的初值t1 = 2

	st.w $t0,$a0,0    #将t0中的值存储到arrays[0]中
	st.w $t1,$a0,4    #将t0中的值存储到arrays[1]中

	ld.w $t2,$a0,0    #将arrays[0]中的值加载到t2中 t2 = 1  
	ld.w $t3,$a0,4	  #将arrays[1]中的值加载到t3中 t3 = 2
```
#### 6.1.7 伪指令测试

```
.data
fibs: .word 0 : 12
 .text
 li.w $t2,0x0f0f0f0f    #加载32位立即数 t2 = 0x0f0f0f0f
 
 la $t3($t0)         #将t0中的地址加载到t3中             t3= 0xfffffffc
 la $t4,-4           #将有符号立即数看作一个地址加载到t4中 t4 = 0xfffffffc
 la $t5,0x0f0f0f0f   #将32位立即数看作一个地址加载到t5中  t5 = 0x0f0f0f0f
 la $t6,fibs         #将fibs的地址加载到t6中            t6 = 0x10010000
 
 st.w $t0,($t6)   #将t0寄存器中的数据储存到t6的地址中 t6中是fibs第一个地址  fibs[0] = 0xfffffffc
 st.w $t0,-256    #将t0寄存器中的数据存储到-256对应的地址中               (-256) = 0xfffffffc
 st.w $t1,0x10010004 #将t1寄存器中的数据储存到fibs第二个地址中            fibs[1] = 0x00000f0f
 st.w $t2,8($t6)   #将t7寄存器中的数据储存到fibs第三个地址中              fibs[2] = 0x0f0f0f0f

 ld.w $a0,($t6)       #将fibs[0]地址处的值赋给a0           a0 = 0xfffffffc
 ld.w $a1,-256        #将-256对应的地址中数据赋给a1         a1 = 0xfffffffc
 ld.w $a2,4($t6)      #将fibs[1]中的值赋给a2              a2 = 0x00000f0f

```
### 2.程序编写测试

#### 6.2.1 斐波那契数列测试

```
.data
    fibs: .word 0:12       # 定义一个存储斐波那契数的数组，初始化为12个元素的0
    size: .word 12         # 定义一个存储数组大小的变量，值为12
.text
    la $t0, fibs           # 将fibs数组的起始地址加载到寄存器$t0
    la $t5, size           # 将size变量的地址加载到寄存器$t5
    ld.w $t5, $t5, 0       # 将size变量的值加载到寄存器$t5（数组的小）
    li.w $t2, 1            # 将立即数1加载到寄存器$t2
    st.w $t2, $t0, 0       # fibs[0] = 1
    st.w $t2, $t0, 4       # fibs[1] = 1
    addi.w $t1, $t5, -2    # 将size减2存储到寄存器$t1（作为循环计数器）

loop:
    ld.w $t3, $t0, 0       # $t3 = fibs[n]
    ld.w $t4, $t0, 4       # $t4 = fibs[n+1]
    add.w $t2, $t3, $t4    # $t2 = fibs[n] + fibs[n+1]
    st.w $t2, $t0, 8       # Store fibs[n+2] = fibs[n] + fibs[n+1]
    addi.w $t0, $t0, 4     # 将$t0的值加4，指向数组的下一个元素
    addi.w $t1, $t1, -1    # 将循环计数器$t1减1
    bgtz $t1, loop         # 如果循环计数器$t1大于0，跳转到loop继续循环
    la $a0, fibs           # 将fibs数组的起始地址加载到寄存器$a0
    add.w $a1, $zero, $t5  # 将$t5（数组大小）加载到寄存器$a1
    b print                # 跳转到print标签

# print标签下的代码用于打印斐波那契数的标题
.data
    head: .asciz "The Fibonacci numbers are:"   # 定义斐波那契数的标题字符串
    space:.asciz " /n"                          # 定义一个字符串，包含一个空格
.text

print:
    add.w $t0, $zero, $a0  # 将$a0的值（fibs数组的地址）加载到寄存器$t0
    add.w $t1, $zero, $a1  # 将$a1的值（数组大小）加载到寄存器$t1

# out标签下的代码用于逐个打印斐波那契数
out:
    la $a0, head           # 将标题字符串的地址加载到寄存器$a7
    li.w $a7, 4            # 设置系统调用号为4（打印字符串）
    syscall 0
    ld.w $a0, $t0, 0       # 将$t0指向的数组元素的值加载到寄存器$a0
    li.w $a7, 1
    syscall 0
    la $a0, space          # 将空格字符串的地址加载到寄存器$a0
    li.w $a7, 4
    syscall 0
    addi.w $t0, $t0, 4
    addi.w $t1, $t1, -1
    bgtz $t1, out
    b exit                 # 如果所有斐波那契数都已打印完毕，则跳转到exit标签退出程序

exit:
    li.w $a7,10            # 设置系统调用号为10（退出程序）
    syscall 0              # 执行系统调用

```
#### 6.2.2 插入排序算法测试

```
.data
	arrays:.word 0:12        # 定义数组arrays，包含12个4字节的元素
.text
	la $a6,arrays            # 将数组arrays的地址加载到寄存器$a6

getLength:
	li.w $a7, 5              # 设置系统调用号为5，这里假设5是读取数组长度的系统调用
	syscall 0                # 执行系统调用
	move $t0, $a0            # 将数组长度存储到$t0
	li.w $a2 0               # 设置计时器初始值
	move $a3 $a6             # 设置偏移量初始值

getNumber:
	beq $a2, $t0, deliverParam  # 如果读取完成 就进入排序
	li.w $a7 5                  # 读取数据
	syscall 0
	st.w $a0, $a3, 0         # 将数组存储到内存中
	addi.w $a3, $a3, 4       # 偏移量+4
	addi.w $a2, $a2, 1       # 计数+1
	b getNumber              # 继续循环

deliverParam:
	move $a0, $a6            # 将数组的地址加载到$a0
	move $a1, $t0            # 将数组长度加载到$a1
	b sort                   # 跳转到sort

#s0==i，s1==j，s2==v 地址初始值，s3==Length
sort:
    addi.w $sp, $sp, -20     # 为存储寄存器值在栈上分配空间
    st.w $ra, $sp, 16        # 将返回地址$ra压栈保存
    st.w $s3, $sp, 12        # 将$s3压栈保存
    st.w $s2, $sp, 8
    st.w $s1, $sp, 4
    st.w $s0, $sp, 0

    move $s2, $a0            # 将数组地址$a0保存到$s2
    move $s3, $a1
    li.w $s0, 0              # 初始化外层循环变量i为0

for1tst:  	#第一层循环
    slt  $t0, $s0, $s3       # if $s0 < $s3 (i < n) $t0 = 1
    beq  $t0, $zero, exit1    # if $t0 == 0, 即外层循环结束, 则跳转到exit1
    addi.w $s1, $s0, -1      # j = i – 1
    #记录当前的key=array[i]
    slli.w $t5, $s0, 2       # $t5 = $s0 * 4
    add.w $t6, $t5, $s2
    ld.w $t7, $t6, 0

for2tst:       #第二层循环
    slti $t0, $s1, 0         # $t0 = 1 if $s1 < 0 (j < 0)
    bne $t0, $zero, exit2    # if $s1 < 0，即内层循环结束，则跳转到exit2
    slli.w $t1, $s1, 2       # $t1 = j * 4
    add.w $t2, $s2, $t1      # $t2 = v + (j * 4)
    ld.w $t3, $t2, 0         # $t3 = v[j]
    ld.w $t4, $t2, 4         # $t4 = v[j + 1]
    slt $t0, $t4, $t3        # if $t4 < $t3 (v[j + 1] < v[j]) $t0 = 1
    beq $t0, $zero, exit2    # if $t4 >= $t3，即无需交换，则跳转到exit2
    bl swap                  # 调用swap过程进行交换
    addi.w $s1, $s1, -1      # j–-
    b for2tst                # 继续内层循环

swap:
	st.w $t3, $t2, 4         # 将$t3存储到v[j + 1] 
	st.w $t4, $t2, 0         # 将$t4存储到v[j]
	jr $ra                   # 返回到调用swap的地方

exit2:
    addi.w $s0, $s0, 1       # i++
    slli.w $t5, $s1, 2
    add.w $t5, $t5, $s2
    st.w $t7, $t5, 4         # 将key存储到array[j+1]
    b for1tst                # 继续外层循环

exit1:
	#还原现场
    ld.w $s0, $sp, 0         # 从栈中恢复$s0
    ld.w $s1, $sp, 4
    ld.w $s2, $sp, 8
    ld.w $s3, $sp, 12
    ld.w $ra, $sp, 16
    addi.w $sp, $sp, 20
    #jirl $zero,$ra, 0       # return to calling routine
```
#### 6.2.3	蒙特卡洛算法求解	$\pi$ 浮点测试

```
.data #初始化数据
	s:.float 4.0
	one:.float 1.0
	cnt:.float 100000.0
	pi:.word 0:1
.text
	li.w $t1,100000
	#加载正方形的面积到f3
	la $t0,s
	fld.s $f3,$t0,0
	la $t0,one
	fld.s $f11,$t0,0
	la $t0,cnt
	fld.s $f4,$t0,0
	
loop:	#循环随机获取X,Y数据
	li.w $a7,43
	syscall 0
	fadd.s $f1,$f0,$f31
	syscall 0
	fmul.s $f1,$f1,$f1
	fmul.s $f0,$f0,$f0
	fadd.s $f2,$f0,$f1	#f2存放X^2+Y^2
	fcmp.clt.s $fcc0,$f2,$f11
	bcnez $fcc0,add
	
	#add函数返回位置
ret:	
	addi.w $t2,$t2,1
	bne $t1,$t2,loop
	#得到结果
	fdiv.s $f0,$f10,$f4
	fmul.s $f0,$f0,$f3
	la $t1,pi
	fst.s $f0,$t1,0
	b out

	#在圆形内部就+1
add:
	fadd.s $f10,$f10,$f11
	b ret
	
out:	#结束程序，输出pi
	li.w $a7,2
	fmov.s $f12,$f0
	syscall 0
```



### 6.3 前端显示测试

<div align="center">
    <figure>
        <img src=./picture/front-1.png alt="斐波那契数列测试程序的编写界面前端" />
        <figcaption>
            <p>
               	 图8.斐波那契数列测试程序的编写界面前端
            </p>
        </figcaption>
    </figure>
</div>

<div align="center">
    <figure>
        <img src=./picture/front-2.png alt="对斐波那契数列程序的编译后界面前端"/>
        <figcaption>
            <p>
               	 图9.对斐波那契数列程序的编译后界面前端
            </p>
        </figcaption>
    </figure>
</div>

### 6.4 拓展功能测试

​		仅对实现和展示较为复杂的拓展功能进行测试展示。

#### 6.4.1 BHT simulator

<div align="center">
    <figure>
        <img src=./picture/BHT.png alt="分支跳转记录功能"/>
        <figcaption>
            <p>
               	 图10.分支跳转记录功能
            </p>
        </figcaption>
    </figure>
</div>

#### 6.4.2 LoongArch X-ray

<div align="center">
    <figure>
        <img src=./picture/datapath.gif alt="数据通路模拟展示"/>
        <figcaption>
            <p>
               	 图11.数据通路模拟展示
            </p>
        </figcaption>
    </figure>
</div>

## 7. 遇到的主要问题和解决方法

### 7.1 LoongArch指令的不熟悉

#### 问题描述：
​		LoongArch作为一种新的处理器架构，开发团队对于LoongArch指令集不够熟悉，这影响了开发进度和代码编写的准确性。

#### 解决方法
- **深入学习**：团队成员投入时间深入学习LoongArch指令集架构，包括：
    - 阅读官方文档
    - 参与在线课程

- **实践操作**：通过编写和测试简单的汇编程序来加深对LoongArch指令集的理解。

### 7.2  Mars编写时代码较为过时的语法修改

#### 问题描述
​		Mars模拟器的原代码基于较早版本的Java编写，部分语法和库可能不再被现代Java版本所支持。

#### 解决方法
- **代码审查**：对现有代码进行详细的审查，明确哪些部分需要更新。
- **逐步更新**：逐步替换过时的语法和库，以确保兼容性和性能。
- **测试**：更新后进行详尽的测试，以确保模拟器的功能和性能没有受到影响。

### 7.3  Mips和LoongArch特性不同导致的冲突

#### 问题描述
​		Mars原本支持MIPS架构，而LoongArch与MIPS是两种不同的处理器架构，在某些特性上存在差异，这导致了代码冲突和功能不兼容的问题。

#### 解决方法
- **架构对比**：详细对比MIPS和LoongArch的架构差异，列出二者不兼容的特性。
- **代码处理**：对冲突的代码进行模块化处理，实现LoongArch架构特定的代码分支。

### 7.4 调试和性能优化的挑战

#### 问题描述
​		随着Lars对LoongArch架构功能的持续增加，导致代码调试逐渐困难，性能逐渐降低。

#### 解决方法

- **模块化调试**：对指令集所相关的指令进行模块化集成测试，对扩展功能进行系统测试，实时关注前后端是否有接口冲突和错误。
- **代码优化**：对代码进行优化，通过改进算法和数据结构以提高性能。

## 8. 分工和协作

<table border="1">
     <caption>表10.项目分工表</caption>
    <tr>
        <th>项目工作</th>
        <th>开发人员</th>
    </tr>
    <tr>
        <td>指令集实现</td>
        <td>熊浩然、杨余松</td>
    </tr>
    <tr>
        <td>前端界面实现</td>
        <td>冼俊杰</td>
    </tr>
     <tr>
        <td>帮助文档编写</td>
        <td>熊浩然、杨余松</td>
    </tr>
    <tr>
        <td>伪指令拓展编写</td>
        <td>熊浩然</td>
    </tr>
    <tr>
        <td>拓展功能实现</td>
        <td>冼俊杰、杨余松</td>
    </tr>
    <tr>
        <td>中断例外实现</td>
        <td>冼俊杰</td>
    </tr>
     <tr>
        <td>测试工作以及Git管理</td>
        <td>冼俊杰</td>
    </tr>
</table>
## 9. 提交仓库目录和文件描述

### 9.1 仓库目录

https://gitlab.eduxiji.net/T202410287992756/project2210132-236065.git

### 9.2 文件描述

```
|————Lars
	|————.idea 	#存放idea项目配置文件
	|————help  	#存放LARS帮助文件中的文档
	|————images	#存放LARS所用到的图片、图标资源
	|————lars	#LARS的主要实现代码
		|————assembler #实现LoongArch 32汇编程序编译过程的代码
		|————loongarch #实现LoongArch 32架构的核心代码，含硬件模拟，指令集模拟
			|————dump          #内存转储模拟代码
			|————hardware      #硬件模拟代码
			|____instructions  #指令集模拟代码
		|————simulator #实现LoongArch 32汇编程序运行过程的代码
		|————tools     #实现拓展工具的代码
		|————util      #自定便于代码编写的方法类代码
		|____venus     #前端GUI实现代码
	|————META-INF	#打包Jar包时自动生成的配置文件
	|————out	    #运行文件
	|————test	    #存放指令集测试汇编程序
	|————docs	    #存放项目文档
		|————picture 	    #存放项目文档所需图片
		|————proj_docs.pdf   #项目文档的pdf格式
		|____proj_docs.md    #项目文档的markdown格式
	|————Lars.jar    #Lars打包的Jar包文件
	|————Lars.java   #Lars的启动主类
	|————LoongArchXRayOpcode.xml  #存放X-ray工具相关的信息
	|____PseudoOps.txt			 #定义伪指令的文件
```

### 9.3 开源文件使用说明

本项目根据项目需求，使用了相应的开源项目。并且对相应的开源项目文件保留了其原有的开源协议声明。

同时，本项目遵循大赛要求，根据相应协议进行开源。

项目源代码遵循 **GPL V3.0** 开源协议。

项目相关文档材料遵循 **CC-BY-SA 4.0** 开源协议。

#### 9.3.1  MIPS Assembler and Runtime Simulator 4.5 

**MIPS Assembler and Runtime Simulator**下面简称**Mars**，是一个用于 MIPS 汇编语言编程的轻量级交互式开发环境（IDE）。它由 **Pete Sanderson** 和 **Kenneth Vollmar** 在 **Missouri State University** 开发。

本项目基于Mars的框架进行开发，在Mars框架的基础上，修改了其对MIPS的支持，使其能够支持LoongArch 32精简指令集的汇编程序编写、编译、运行和调试等功能。并且本项目针对LoongArch 32精简指令集做了对应的拓展功能支持和处理。

Mars 4.5的开源协议为 [**MIT**](https://opensource.org/license/mit) 协议。以下是Mars 4.5 的官网链接。

[Mars 4.5 官网链接](http://courses.missouristate.edu/KenVollmar/MARS/) `http://courses.missouristate.edu/KenVollmar/MARS/`

#### 9.3.2 Quadruple

**Quadruple** 是用于四精度浮点运算的 Java 类。其主要作用是进行高精度的浮点运算模拟。

在本项目中，Quadruple主要用于浮点运算处理中，对浮点运算过程中较高精度的中间结果模拟。

Quadruple的开源协议为 [**Apache 2.0**](http://www.apache.org/licenses/LICENSE-2.0) 协议。以下是Quadruple的GitHub仓库链接。

[Quadruple Github链接](https://github.com/m-vokhm/Quadruple?tab=readme-ov-file) `https://github.com/m-vokhm/Quadruple?tab=readme-ov-file`

## 10. 比赛收获

​		在本次比赛中，我们小组学习了许多关于LoongArch架构指令集的相关知识，深入了解和研究了LoongArch指令集的实现和作用，这让我们对国产CPU架构有了更深一层的理解，作为计算机类专业的大学生，我们对国产CPU和国产架构有了更深入的认识，也让我们对CPU的自主化研究有了自信和动力，使我们越发想要投入到中国计算机领域的建设中。

​		同时，本次的项目开发是小组内的成员协作完成的，这既锻炼了我们的团队合作能力，也让我们对协作分工有了更深入的认识，提高了合作效率。

​		我们在比赛中收获累累硕果，这将是我们未来学习和工作生活中重要的一次锻炼和学习的机会。


[^2]: 龙芯开源社区网址：[http://www.loongnix.cn/](http://www.loongnix.cn/)

[^1]: 汪文祥 邢金璋 等著