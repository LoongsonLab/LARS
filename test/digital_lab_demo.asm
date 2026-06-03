# Digital Lab Sim 演示程序
# 功能: 在两个七段数码管上从00计数到FF，然后循环
# 使用方法:
#   1. 在LARS中打开此文件并编译 (Assemble)
#   2. 打开 Tools -> Digital Lab Sim
#   3. 点击 "Connect to LARS"
#   4. 运行程序 (Run)
# 观察数码管上的数字变化

.text
.globl main

main:
    lu12i.w $s0, -16
    ori     $s0, $s0, 0x010      # 0xFFFF0010: 右侧数码管
    lu12i.w $s1, -16
    ori     $s1, $s1, 0x011      # 0xFFFF0011: 左侧数码管
    li.w    $s2, 0

count_loop:
    andi    $t0, $s2, 0x0F       # 低4位
    srli.w  $t1, $s2, 4          # 高4位

    la      $t2, seg_table

    # 更新右侧数码管
    slli.w  $t0, $t0, 2
    add.w   $t3, $t2, $t0
    ld.w    $t4, $t3, 0
    st.b    $t4, $s0, 0

    # 更新左侧数码管
    slli.w  $t1, $t1, 2
    add.w   $t3, $t2, $t1
    ld.w    $t4, $t3, 0
    st.b    $t4, $s1, 0

    # 延时，避免变化太快看不清
    li.w    $t5, 3
delay_loop:
    addi.w  $t5, $t5, -1
    bne     $t5, $zero, delay_loop

    addi.w  $s2, $s2, 1
    andi    $s2, $s2, 0xFF
    b       count_loop

.data
.align 2
seg_table:
    .word 0x0000003F
    .word 0x00000006
    .word 0x0000005B
    .word 0x0000004F
    .word 0x00000066
    .word 0x0000006D
    .word 0x0000007D
    .word 0x00000007
    .word 0x0000007F
    .word 0x0000006F
    .word 0x00000077
    .word 0x0000007C
    .word 0x00000039
    .word 0x0000005E
    .word 0x00000079
    .word 0x00000071

