# 测试：64位立即数加载指令 li.d

.text
.globl main

main:
    # 测试64位立即数加载 li.d
    li.d $r12, 0x100000000     # r12 = 0x100000000
    
    # 测试大数
    li.d $r13, 0x123456789ABCDEF0  # r13 = 0x123456789ABCDEF0
    
    # 测试负数
    li.d $r14, -1000            # r14 = -1000
    
    # 测试边界值
    li.d $r15, 0x7FFFFFFFFFFFFFFF   # 最大正数
    li.d $r16, 0x8000000000000000   # 最小负数
    
    # 正常退出
    li.w $r11, 10
    syscall 0
