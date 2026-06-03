.text
.globl main
main:
    # 1. 将基地址加载到寄存器 (修改为 0x10040000 对应的立即数)
    lu12i.w $t0, 0x10040        # $t0 = 0x10040000 (Bitmap Display 的 Base address)

    # 2. 准备颜色数据
    lu12i.w $t1, 0x00FF0        # $t1 = 0x00FF0000 (红色)
    lu12i.w $t2, 0x0000F        
    ori     $t2, $t2, 0x0F00    # $t2 = 0x0000FF00 (绿色)
    ori     $t3, $zero, 0x00FF  # $t3 = 0x000000FF (蓝色)

    # 3. 写入内存，开始画图
    st.w $t1, $t0, 0            # 在第 1 个像素（左上角）画红色
    st.w $t2, $t0, 4            # 在第 2 个像素画绿色 (+4 字节，因为一个字是4字节)
    st.w $t3, $t0, 8            # 在第 3 个像素画蓝色 (+8 字节)
    
    # 4. 退出程序 (LoongArch 的 Linux 系统调用号)
    li.w $a7, 93                # syscall 93: exit
    syscall 0
