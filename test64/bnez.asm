# 测试：分支不等于零指令 bnez

.text
.globl main

main:
    # 测试分支不等于零 bnez（用 bne $r12, $r0, label 等价表示）
    li.d $r12, 1000
    bne $r12, $r0, not_zero  # 不等于零则跳转
    li.d $r13, 0             # 不应该执行
    b end

not_zero:
    li.d $r13, 1             # 应该执行

end:
    # 正常退出
    li.w $r11, 10
    syscall 0
