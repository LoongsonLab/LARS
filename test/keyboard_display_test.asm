# Keyboard and Display MMIO 测试程序
# 功能: 从键盘读取字符，回显到显示区
#
# 使用方法:
#   1. 在LARS中打开此文件并编译 (Assemble)
#   2. 打开 Tools -> Keyboard and Display MMIO Simulator
#   3. 点击 "Connect to LARS"
#   4. 运行程序 (Run)
#   5. 在 Keyboard 区域输入字符，观察 Display 区域的输出
#
# 预期结果:
#   - 在键盘区输入任意字符
#   - Display区域会显示: "You typed: <字符>"
#   - 输入 'q' 退出程序
#
# MMIO寄存器映射:
#   0xffff0000 - Receiver Control (键盘Ready bit)
#   0xffff0004 - Receiver Data (键盘字符ASCII码)
#   0xffff0008 - Transmitter Control (显示Ready bit)
#   0xffff000c - Transmitter Data (显示字符)

.text
.globl main

main:
    la      $a0, welcome_msg
    bl      print_string

echo_loop:
wait_key:
    lu12i.w $t0, -16
    ld.w    $t1, $t0, 0
    beq     $t1, $zero, wait_key

    lu12i.w $t0, -16
    ori     $t0, $t0, 0x004
    ld.w    $s1, $t0, 0

    li.w    $t3, 113
    beq     $s1, $t3, exit_program

    la      $a0, typed_msg
    bl      print_string

    move    $a0, $s1
    bl      print_char

    li.w    $a0, 10
    bl      print_char

    b       echo_loop

exit_program:
    la      $a0, goodbye_msg
    bl      print_string
    li.w    $a0, 10
    syscall 0

print_string:
    move    $t4, $a0
ps_loop:
    ld.bu   $t5, $t4, 0
    beq     $t5, $zero, ps_done

wait_tx:
    lu12i.w $t6, -16
    ori     $t6, $t6, 0x008
    ld.w    $t7, $t6, 0
    beq     $t7, $zero, wait_tx

    lu12i.w $t6, -16
    ori     $t6, $t6, 0x00c
    st.w    $t5, $t6, 0

    addi.w  $t4, $t4, 1
    b       ps_loop
ps_done:
    jr      $ra

print_char:
wait_tx2:
    lu12i.w $t6, -16
    ori     $t6, $t6, 0x008
    ld.w    $t7, $t6, 0
    beq     $t7, $zero, wait_tx2

    lu12i.w $t6, -16
    ori     $t6, $t6, 0x00c
    st.w    $a0, $t6, 0
    jr      $ra

.data
.align 2

welcome_msg:
    .ascii "=== Keyboard Echo Test ===\n"
    .ascii "Type characters:\n"
    .byte 0

typed_msg:
    .ascii "You typed: "
    .byte 0

goodbye_msg:
    .ascii "\nGoodbye!\n"
    .byte 0
