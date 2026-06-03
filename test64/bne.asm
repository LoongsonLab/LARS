# 测试：分支不等指令 bne

.text
.globl main

main:
    # 测试分支不等 bne
    li.d $r12, 1000
    li.d $r13, 2000
    bne $r12, $r13, not_equal  # 不等则跳转
    li.d $r14, 0              # 不应该执行
    b end

not_equal:
    li.d $r14, 1              # 应该执行

end:
    # 正常退出
    li.w $r11, 10
    syscall 0
