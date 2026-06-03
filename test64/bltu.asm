# 测试：分支无符号小于指令 bltu

.text
.globl main

main:
    # 测试分支无符号小于 bltu
    li.d $r12, 1000
    li.d $r13, 2000
    bltu $r12, $r13, less_unsigned  # 无符号小于则跳转
    li.d $r14, 0                    # 不应该执行
    b end

less_unsigned:
    li.d $r14, 1                    # 应该执行

end:
    # 正常退出
    li.w $r11, 10
    syscall 0
