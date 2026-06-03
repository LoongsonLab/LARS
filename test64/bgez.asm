# 测试：分支大于等于零指令 bgez

.text
.globl main

main:
    # 测试分支大于等于零 bgez
    li.d $r12, 1000
    bgez $r12, greater_equal_zero  # 大于等于零则跳转
    li.d $r13, 0                    # 不应该执行
    b end

greater_equal_zero:
    li.d $r13, 1                    # 应该执行

end:
    # 正常退出
    li.w $r11, 10
    syscall 0
