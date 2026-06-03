# 测试：分支相等指令 beq

.text
.globl main

main:
    # 测试分支相等 beq
    li.d $r12, 1000
    li.d $r13, 1000
    beq $r12, $r13, equal      # 相等则跳转
    li.d $r14, 0              # 不应该执行
    b end

equal:
    li.d $r14, 1              # 应该执行

end:
    # 正常退出
    li.w $r11, 10
    syscall 0
