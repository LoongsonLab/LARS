# **LoongArch汇编教学系统设计文档大纲**  

## 1. 目标描述  
* **兼容性扩展：** 为Mars增添对LoongArch架构的支持，使其能够模拟和执行LoongArch汇编语言编写的程序。满足LoongArch架构教学和开发需求。  
* **指令集实现：** 实现LoongArch指令集的核心部分，包含约50条基础指令。这些指令应该覆盖基本操作，以便用户能够编写和执行基础的汇编程序。  
* **交互式开发体验：** 确保LoongArch架构下的Mars能够提供与MIPS相似的交互式开发体验。这包括代码编辑、调试、性能分析和即时反馈等功能。  
* **教学适用性：** 考虑到Mars在教育领域的广泛应用，新增添的LoongArch支持应该易于理解和使用，以适应不同层次的教学需求。提供相应的教学资源和示例代码，帮助学生更好地学习和掌握LoongArch架构。  
* **代码可移植性：** 鼓励开发者在实现LoongArch支持时考虑到代码的可移植性，使得从MIPS迁移到LoongArch的程序转换尽可能简单，降低学习曲线和迁移成本。   
* **文档和指南：** 提供全面的文档和使用指南，详细描述如何在Mars中使用LoongArch架构，包括快速入门、API参考和常见问题解答等。  

## 2. 比赛题目分析和相关资料调研  
###  比赛题目分析：  
本次比赛的目标是为Mars增添对LoongArch架构的支持，并实现部分或全部LoongArch指令集，以支持Mars的大部分特性。   
###  相关资料调研：
* >《汇编语言（基于 LoongArch 指令系统）》[^1]教材结合 LoongArch 指令集，从计算机系统的角度阐述了汇编语言的理解和应用以及描述了计算机系统的组成及硬、软件的关系。
* >龙芯开源社区[^2]和相关Gitee项目为开发者提供了交流和合作的平台，促进了LoongArch生态的健康发展.
* >LoongArch指令集具有RISC特征，采用定长指令和规整的编码格式，融合了MIPS和RISC-V的优点.
* >为实现LoongArch支持，开发者可以参考LoongArch指令集手册，了解指令集的详细信息和使用方法。

## 3. 系统框架设计  
### 1.设计逻辑框架

![Lars汇编模拟器](.\picture\Lars汇编模拟器.png)

### 2.设计开发框架

​	Lars沿用Mars的java.swing的图形库进行设计，依据该图形库，Lars的开发框架为**MVC（Model View Controller）**设计框架，即将Lars主要分成模型，视图，控制器三部分进行开发。

![image-20240502175204011](.\picture\MVC框架图.png)

### 3.设计物理框架

​	Lars作为本地运行的汇编模拟器，只涉及到用户本身的计算机。

## 4. 开发计划  
### 1.需求分析和设计阶段：
1. 将支持MIPS的汇编模拟器Mars进行底层代码的修改，改成支持LoongArch32位精简指令集的Lars汇编模拟器。
2. 对Mars的部分如数据通路模拟，分支跳转记录等拓展工具进行修改，将其修改成支持LoongArch32位精简指令集的拓展工具。
3. 结合LoongArch32位精简指令集，修改Mars的帮助文档，注释等，便于其对LoongArch的汇编教学。
### 2.核心功能开发阶段：
#### 1.环境搭建：

##### 	1.JDK版本：

	java version "20.0.1" 2023-04-18
	Java(TM) SE Runtime Environment (build 20.0.1+9-29)
	Java HotSpot(TM) 64-Bit Server VM (build 20.0.1+9-29, mixed mode, sharing)
##### 	2.IDE环境：

​		IntelliJ IDEA 2023.1.3

##### 	3.Mars版本:

​	

#### 2.LoongArch32精简指令集支持

##### 1.指令格式:

​		指令集的格式根据LoongArch32精简指令集文档信息进行实现，分为9种典型的指令集格式，但对部分指令格式与典型的指令集格式有所不同，所以在编码的过程中，为其增加额外的指令格式符。

​	

[^LoongArch32位精简指令集的9种典型指令格式]: ![LoongArch32位精简指令集的9种典型指令格式](C:.\picture\9种典型指令格式.png)



[^开发过程中实现的指令格式]: ![image-20240427114150319](.\picture\指令格式实现.png)



##### 2.指令语句

​	对于不同的指令集语句，Lars实现了对其：样例描述、机器码、语句作用、语句格式等性质的描述。

##### 3.指令模拟

Lars沿用了Mars的编译和程序模拟运行的过程，并在其基础上对LoongArch的支持作了修改。

在编译的过程中，编译器会对文本进行拆分，区分.text域的指令和.data域的变量。然后对指令语句进行拆分，对语句的变量，编译器助记符等进行具体意义的转述，将其转换为初步的汇编语句，然后再对初步的汇编语句转换为二进制机器码，最后进行程序的组装和执行。

在指令的模拟过程中，单个指令在编写时就赋予了其功能的模拟过程，例如下图所示的指令	$add.w $

其获取原指令中的rk,rj中的值，然后将rk,rj中的值求和用以更新rd的值。实现了3R求和操作指令。

[^add.w指令的实现]: ![image-20240427115936106](C:.\picture\指令实现样例.png)



##### 4.伪指令实现

基于Mars对Mips的伪指令实现，Lars为了便于程序的开发和LoongArch汇编的教学，也对Lars添加了对伪指令的支持。

Lars的伪指令的具体实现方式是：

​	1.在编译阶段识别伪指令

​	2.对伪指令的操作进行实际指令集指令的拆分

​	3.实现拆分后的指令集指令以实现伪指令

Lars实现了部分汇编程序编写过程中常用的一些伪指令，如

**la**(Load Address)	**li**(Load Immediate)	**move**(Move value of  register 1 to register 2)

**nop**(null instruction)	**jirl**(Return the function call) ...

其中部分伪指令来自于LoongArch官方文档

[^官方文档所提供的伪指令]: ![image-20240427121551399](.\picture\伪指令.png)



部分指令沿用Mars的写法，但对其进行LoongArch化的修改。



#### 3.用户界面开发：

开发用户友好的界面，包括代码编辑器和模拟器控制面板。

### 3.调试和性能优化阶段：

#### 1.调试

##### 1.单元调试

​	对Lars的程序最小可测单位进行单元的调试，对主要修改代码功能的函数方法和类定义进行分析调试，测试代码的鲁棒性和可行性。

##### 2.集成调试

​	在单元调试完成验收的基础上，对各单元的集成单位进行调试。将部分模块进行组合的测试，比如在Lars中，对指令集所相关的指令执行模拟，指令编译，指令编写等模块进行集成的测试，从而发现不同模块中是否存在接口的错误和冲突。

##### 3.系统调试

​	在集成调试完成验收的基础上，对各模块进行组合测试。在本项目中，主要分成前端和后端的系统测试：后端中主要测试汇编程序编译，执行，输出以及硬件的模拟过程代码的测试；前端中主要测试GUI的显示以及前后端接口的测试。

​	在该调试过程中，事先编写一定数量的LoongArch汇编程序进行系统的测试，在测试的过程中关注指令的执行情况，程序的运行状态，实时关注前后端是否接口冲突和错误。

##### 4.用户验收调试

​	在所有代码测试完成的基础上，程序进行试运行，邀请一些学习汇编语言的学生和教师进行试用。在用户的验收反馈中获取程序在代码测试过程中未发现的问题，从而进行及时的修改和更正。

​	

#### 2.性能优化

##### 1.代码优化

​	对程序进行代码层面的优化，减少不必要的运算，运用算法和数据结构以减少内存的分配和时间的占用。

​	比如在指令集的遍历中，可以事先对指令数组进行哈希化，在哈希表中查询指令，可以优化指令的编译速度。

##### 2.并发与并行

​	对程序进行并发和并行的优化

### 4.扩展功能开发阶段：

#### 1.扩展功能分析

Lars的主要扩展功能来自于Mars的tool工具，此工具栏包含多种辅助指令分析和汇编编程的各种扩展工具。Lars的扩展功能开发就是将这些工具进行LoongArch指令集的适配。

扩展功能主要包含以下方面：

1.BHT simulator：

分支跳转模拟器，用于记录分支跳转语句的执行，提供跳转语句的执行地址，目标地址，以及在跳转的过程中目标地址是否被占用，从而记录跳转的正确率。

2.Instruction counter:	

指令计数器，用于记录每种格式指令的执行次数和指令数量占比。

3.Instruction statistics:	

指令统计器，用于记录每种指令所调用主要硬件的数量。

4.Floating point representation:	

浮点数表示器，用于将浮点数显示成32bit的IEEE754标准机器码。

5.LoongArch Xrays:	

指令硬件执行模拟器，用于模拟显示不同类型指令在硬件中执行的数据通路，在与程序连接后，可以给出每一步执行指令的数据通路和指令的机器码拆分。

6.Screen magnifier:	

屏幕放大镜，用于屏幕的放大。



#### 2.扩展功能开发

扩展功能的开发基于Java的swing图形库，并且沿用了AbstractMarsToolAndApplication抽象类作为此类功能与用户编写的LoongArch汇编程序进行接口连接，监听程序执行，使拓展功能工具能够实时根据指令运行而进行相应功能的运行。

##### 1.BHT simulator

在程序运行过程中，读取当前指令，判断指令是否为分支指令，若是分支指令则读取该分支指令的属性，判断分支进行是否执行成功，并且记录该指令的运行。

##### 2.Instruction counter

读取当前指令，根据指令的类型进行计数，并且计算指令在已执行指令中数目的占比，然后显示。

##### 3.Instruction statistics

读取当前指令，根据指令所调用的硬件方式进行计数。

##### 4.Floating point representation

展示浮点数的754表示，显示机器码。

##### 5.LoongArch Xrays:	

读取当前指令，根据当前指令格式和硬件调用情况进行数据通路演示绘图。

绘图数据从xml文件中读取，将LoongArch的数据通路每一条通路作为顶点存储，在绘图过程中根据相应的指令格式选择相应的颜色进行绘图，表示不同路线的选通和执行。



#### 3.扩展功能调试

### 5.需求文档编写阶段：



1.需求文档目标



2.需求文档内容



3.需求文档修正

## 5. 比赛过程中的重要进展  



1.项目确立



2.主要指令集的实现



3.LoongArch程序的可执行



4.扩展功能实现



5.README文档编写

## 6. 系统测试情况  

1.指令集测试

算术运算测试：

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

逻辑运算测试：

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

移位运算测试：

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

无条件跳转测试：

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

有条件跳转测试：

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

存储和读取测试：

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

伪指令测试：

```
.data
fibs: .word 0 : 12
 .text
 li $t0,-4            #加载有符号数   t0 = 0xfffffffc
 li $t1,0x00000f0f    #加载无符号数   t1 = 0x00000f0f
 li $t2,0x0f0f0f0f    #加载32位立即数 t2 = 0x0f0f0f0f
 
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



2.程序编写测试

斐波那契数列测试：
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
    space:.asciz " \n"                          # 定义一个字符串，包含一个空格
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

插入排序算法测试：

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

3.前端显示测试



4.运行环境测试

## 7. 遇到的主要问题和解决方法 

1.LoongArch指令的不熟悉



2.Mars编写时代码较为过时的语法修改



3.Mips和LoongArch特性不同导致的冲突

## 8. 分工和协作  

1.指令集相关代码编写



2.前端界面的优化和LoongArch化



3.帮助文档的编写



4.伪指令拓展



5.扩展功能实现

## 9. 提交仓库目录和文件描述  

1.仓库目录



2.文件描述

## 10. 比赛收获
[^1]:汇编语⾔（基于 LoongArch 指令系统）是由清华大学张悠慧教授编写，龙芯中科对本书出版提供相应的支持.
[^2]:龙芯开源社区网址：<http://www.loongnix.cn/>