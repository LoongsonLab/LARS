# 测试：分支小于指令 blt

.text
.globl main

main:
    # 测试分支小于 blt
    li.d $r12, 1000
    li.d $r13, 2000
    blt $r12, $r13, less       # 小于则跳转
    li.d $r14, 0              # 不应该执行
    b end

less:
    li.d $r14, 1              # 应该执行

end:
    # 正常退出
    li.w $r11, 10
    syscall 0
