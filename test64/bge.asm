# 测试：分支大于等于指令 bge

.text
.globl main

main:
    # 测试分支大于等于 bge
    li.d $r12, 2000
    li.d $r13, 1000
    bge $r12, $r13, greater_equal  # 大于等于则跳转
    li.d $r14, 0                   # 不应该执行
    b end

greater_equal:
    li.d $r14, 1                   # 应该执行

end:
    # 正常退出
    li.w $r11, 10
    syscall 0
