# 最简单的地址例外测试

.text
.globl main

main:
    # 直接测试：加载一个明确未对齐的地址
    li.w $t0, 1               # 地址 = 1（明显未对齐）
    ld.w $t1, $t0, 0          # 应该触发例外
    
    # 如果没触发，打印999
    li.w $a0, 999
    li.w $a7, 1
    syscall 0
    
    # 退出
    li.w $a7, 10
    syscall 0




