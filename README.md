# **LoongArch Assembler and Runtime Simulator-龙芯汇编程序运行模拟器**

## 1. 项目介绍

LoongArch Assembler and Runtime Simulator(下面简称LARS)，是支持LoongArch 32位及64位指令集的汇编程序模拟器。实现汇编程序的编写、编译、运行、调试等功能，并且提供了诸多如数据通路模拟、分支记录等拓展功能，以供LoongArch汇编语言的学习。


更多项目介绍请于[项目文档(markdown)][docs/proj_docs.md]或[项目文件(PDF)][docs/proj_docs.pdf]中进行查询。

项目介绍视频请打开[百度云盘链接](https://pan.baidu.com/s/1jafRe9uBCAJDVH4bYaS9Pw)进行查看。

[docs/proj_docs.md]: docs/proj_docs.md
[docs/proj_docs.pdf]: docs/proj_docs.pdf

### 1.1 项目特点

- 支持LoongArch 32位精简指令集和64位指令集，同时实现整数型与浮点型指令
- 支持64位特色指令：BSTRINS.W/D（位段插入）、SLLI.W/D（逻辑左移）、SRLI.W/D（逻辑右移）、SRAI.W/D（算术右移）等
- 实现32个64位通用寄存器堆（RegisterFile64），支持$r0恒为0的龙芯特性
- 支持Mars的大部分syscall指令
- 支持LoongArch指令集相关的伪指令
- 支持多种拓展工具，如数据通路模拟、分支记录、Cache模拟器等
- 支持龙芯浮点与非浮点的汇编程序异常处理机制流程，支持异常的捕获和记录
- 提供Web版前端，支持浏览器端编写、汇编、调试LoongArch程序

### 1.2 LoongArch 64位指令支持

LARS已扩展支持LoongArch 64位指令集，主要包括：

#### 64位硬件模拟
- **Register64**：64位寄存器类，使用Java `long`类型存储64位值
- **RegisterFile64**：32个64位通用寄存器堆，实现`$r0`恒为0的龙芯特性
- **InstructionDecoder**：指令解码器，根据机器码生成控制信号（alu_op, mem_we, wb_sel等）
- **ControlSignals**：控制信号定义，包含ALU操作码、写回选择、内存读写使能等

#### 64位指令格式
- TWO_R_TYPE：2寄存器型
- THREE_R_TYPE：3寄存器型
- TWO_R_I12_TYPE：2寄存器+12位立即数型
- TWO_R_I16_TYPE：2寄存器+16位立即数型
- BIT_FIELD_TYPE：位操作指令格式

#### 已实现的64位特色指令
| 指令 | 功能描述 |
|------|----------|
| BSTRINS.W | 32位位段插入，结果符号扩展到64位 |
| BSTRINS.D | 64位位段插入 |
| SLLI.W | 32位逻辑左移立即数（0-31位） |
| SLLI.D | 64位逻辑左移立即数（0-63位） |
| SRLI.W | 32位逻辑右移立即数 |
| SRLI.D | 64位逻辑右移立即数 |
| SRAI.W | 32位算术右移立即数 |
| SRAI.D | 64位算术右移立即数 |


### 1.3 Web版前端

LARS提供基于HTTP API的Web版前端，支持在浏览器中进行LoongArch汇编程序的开发和调试。已部署在服务器上，可通过网址`http://42.194.202.80`访问

#### 后端API服务器
- 基于 `com.sun.net.httpserver` 实现
- 默认运行在 `http://127.0.0.1:8080`
- 提供完整的RESTful API接口

#### 主要API端点
| 类别 | 端点 | 功能 |
|------|------|------|
| 运行控制 | `/api/run/assemble`, `/api/run/go`, `/api/run/step`, `/api/run/reset`, `/api/run/stop` | 汇编、运行、单步、重置、停止 |
| 寄存器 | `/api/registers`, `/api/registers/float`, `/api/registers/control` | 通用/浮点/控制寄存器状态 |
| 执行视图 | `/api/execute/text`, `/api/execute/data`, `/api/execute/snapshot` | 文本段、数据段、快照 |
| 文件系统 | `/api/fs/tree`, `/api/fs/file`, `/api/fs/save` | 项目树、文件读写、保存 |
| 工具API | `/api/tools/bht/*`, `/api/tools/cache/*`, `/api/tools/bitmap/*`, `/api/tools/loongarch-xray/*` | 各类调试工具接口 |

#### Web前端功能
- 代码编辑器：语法高亮、行号显示
- 寄存器视图：实时显示通用寄存器、浮点寄存器、控制寄存器状态
- 执行视图：文本段、数据段、标签列表
- 运行控制：汇编、运行、单步执行、重置、停止
- 集成工具：BHT分支预测、Cache模拟器、Bitmap显示、数据通路X-Ray等
- 模型辅助：Agent辅助修正代码报错，生成代码文件

Web前端文件位于 `front_end/` 目录，使用HTML/CSS/JavaScript实现。

### 1.4 项目中所使用的开源项目

本项目根据项目需求，使用了相应的开源项目。并且对相应的开源项目文件保留了其原有的开源协议声明。

#### 1.4.1  MIPS Assembler and Runtime Simulator 4.5

**MIPS Assembler and Runtime Simulator**下面简称**Mars**，是一个用于 MIPS 汇编语言编程的轻量级交互式开发环境（IDE）。它由 **Pete Sanderson** 和 **Kenneth Vollmar** 在 **Missouri State University** 开发。

本项目基于Mars的框架进行开发，在Mars框架的基础上，修改了其对MIPS的支持，使其能够支持LoongArch 32精简指令集的汇编程序编写、编译、运行和调试等功能。并且本项目针对LoongArch 32精简指令集做了对应的拓展功能支持和处理。

Mars 4.5的开源协议为 [**MIT**](https://opensource.org/license/mit) 协议。以下是Mars 4.5 的官网链接。

[Mars 4.5 官网链接](http://courses.missouristate.edu/KenVollmar/MARS/) `http://courses.missouristate.edu/KenVollmar/MARS/`

#### 1.4.2 Quadruple

[**Quadruple**](./lars/Quadruple.java) 是用于四精度浮点运算的 Java 类。其主要作用是进行高精度的浮点运算模拟。

在本项目中，Quadruple主要用于浮点运算处理中，对浮点运算过程中较高精度的中间结果模拟。

Quadruple的开源协议为 [**Apache 2.0**](http://www.apache.org/licenses/LICENSE-2.0) 协议。以下是Quadruple的GitHub仓库链接。

[Quadruple Github链接](https://github.com/m-vokhm/Quadruple?tab=readme-ov-file) `https://github.com/m-vokhm/Quadruple?tab=readme-ov-file`


## 2. 安装和使用说明

### 2.1 安装步骤

#### 2.1.1 运行环境安装

本项目代码基于Java语言编写，项目的编译和运行依赖于Java的外部库。以下是编写项目时，JDK外部库依赖需求：

`Oracle OpenJDK version 21.0.2`

而运行此项目需要至少 Java 8 的环境。

#### 2.1.2 项目克隆

本项目在Gitlab上的远程路径为:`https://gitee.com/holmes3650/lars_web`

### 2.2 使用说明

#### 2.2.1 指令运行

本项目已构建好Jar包，在项目终端下输入指令`java -jar LARS.jar`即可运行。

[Lars.jar]: Lars.jar

#### 2.2.2 编译器运行

如果你希望自己构建Jar包或更改项目源码，可以通过`git clone`克隆本项目路径`https://gitee.com/holmes3650/lars_web.git`

克隆成功后，通过编辑器打开项目根目录下的[Lars.java][Lars.java]文件，对该类文件进行编译运行以进行使用。

[Lars.java]: Lars.java

## 3. 项目示例和代码片段

### 3.1 使用示例

下面演示利用LARS编写和执行一个基于LoongArch 64精简指令集的条件跳转汇编程序。

![程序演示](docs/picture/show.gif)

下面演示对拓展功能`LoongArch X-ray`数据通路展示的演示：

使用方法：编译程序 ->`Tools`-> `LoongArch X-ray` -> `Connect to LoongArch` -> `Step`(单步进行)

![数据通路演示](docs/picture/datapath.gif)

### 3.2 代码片段

以add.d为例，展示语句的实现：

```java
                new BasicInstruction("add.d $t1,$t2,$t3",//指令语句描述
                  "64-bit Addition without overflow : set $t1 to ($t2 add  $t3) no overflow",//指令功能描述
                  BasicInstructionFormat.THREE_R_TYPE,//指令格式
                  "00000000000100001 ccccc bbbbb aaaaa",//机器码格式
                  new SimulationCode() {//模拟实现
                     public void simulate(ProgramStatement statement) throws ProcessingException {
                        long[] operands = statement.getOperands();
                        long t2 = RegisterFile.getValue((int)operands[2]);
                        long t1 = RegisterFile.getValue((int)operands[1]);
                        long sum = t1 + t2;
                        RegisterFile.updateRegister((int)operands[0], sum);
                     }
                  })
```

## 4. 项目结构和文件组织

```
|————Lars
	|————.idea 	#存放idea项目配置文件
	|————help  	#存放LARS帮助文件中的文档
	|————images	#存放LARS所用到的图片、图标资源
	|————lars	#LARS的主要实现代码
		|————assembler #实现LoongArch汇编程序编译过程的代码
		|————loongarch #实现LoongArch架构的核心代码，含硬件模拟，指令集模拟
			|————dump          #内存转储模拟代码
			|————hardware      #硬件模拟代码（含Register64, RegisterFile64, InstructionDecoder等64位支持）
			|____instructions  #指令集模拟代码（含BasicInstructionFormat64等64位指令格式）
		|————simulator #实现LoongArch汇编程序运行过程的代码
		|————tools     #实现拓展工具的代码
		|————util      #自定便于代码编写的方法类代码
		|————venus     #前端GUI实现代码
		|————web       #Web API服务器实现（ApiServer.java）
	|————front_end  #Web版前端
		|————index.html     #Web IDE主页面
		|————styles.css     #样式文件
		|————images/        #图片资源
		|————js/            #JavaScript模块
			|————api.js        #API封装
			|————config.js     #配置
			|————ui-core.js    #UI核心
			|————actions.js    #操作处理
			|————tools/        #工具模块（bht.js, cache.js, xray.js等）
	|————META-INF	#打包Jar包时自动生成的配置文件
	|————out	    #运行文件
	|————test	    #存放指令集测试汇编程序
	|————docs	    #存放项目文档
		|————picture 	                            #存放项目文档所需图片
		|————proj_docs.pdf                           #项目文档的pdf格式
		|————proj_docs.md                            #项目文档的markdown格式
		|————LoongArch64_Implementation_Guide.md      #64位实现指南
		|————64bit_Instructions_Implementation.md     #64位指令实现报告
	|————Lars.jar    #Lars打包的Jar包文件
	|————Lars.java   #Lars的启动主类
	|————LoongArchXRayOpcode.xml  #存放X-ray工具相关的信息
	|____PseudoOps.txt			 #定义伪指令的文件
```

## 5. 开源协议

本项目的比赛代码，技术文档，答辩材料均遵循大赛要求的具体协议进行开源。

### 5.1 源代码开源协议

项目源代码遵循 [**GPL V3.0**][1] 开源协议。

### 5.2 文档开源协议

项目相关文档材料遵循 [**CC-BY-SA 4.0**][2] 开源协议。

[1]:./LICENSE
[2]:./docs/LICENSE.txt


## 6. 致谢

本项目是在指导老师的支持下，由火烧PG5的成员进行项目的开发与完成。在此，本项目队伍再次向指导老师致以衷心的感谢。同时，在项目开发的过程中，也有不少同校的同学对项目的完善和修正给予了帮助，我们对他们的帮助和支持也给予衷心的感谢。

同时，感谢您对本项目的使用与支持。
