# 测试：分支等于零指令 beqz

.text
.globl main

main:
    # 测试分支等于零 beqz（用 beq $r12, $r0, label 等价表示）
    li.d $r12, 0
    beq $r12, $r0, equal_zero  # 等于零则跳转
    li.d $r13, 0               # 不应该执行
    b end

equal_zero:
    li.d $r13, 1               # 应该执行

end:
    # 正常退出
    li.w $r11, 10
    syscall 0
