# 测试：分支小于零指令 bltz

.text
.globl main

main:
    # 测试分支小于零 bltz
    li.d $r12, -1000
    bltz $r12, less_than_zero  # 小于零则跳转
    li.d $r13, 0                # 不应该执行
    b end

less_than_zero:
    li.d $r13, 1                # 应该执行

end:
    # 正常退出
    li.w $r11, 10
    syscall 0
