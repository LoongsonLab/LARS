# 测试：64位移位运算指令

.text
.globl main

main:
    # 测试64位逻辑左移 sll.d
    li.d $r12, 0x0000000000000001
    li.d $r13, 8
    sll.d $r14, $r12, $r13       # r14 = 0x0000000000000100
    
    # 测试64位逻辑右移 srl.d
    li.d $r15, 0x100000000
    li.d $r16, 8
    srl.d $r17, $r15, $r16       # r17 = 0x0000000001000000
    
    # 测试64位算术右移 sra.d
    li.d $r18, 0xFFFFFFFFFFFFFFFF
    li.d $r19, 8
    sra.d $r20, $r18, $r19       # r20 = 0xFFFFFFFFFFFFFFFF (符号扩展)
    
    # 测试立即数逻辑左移 slli.d (0-63位)
    li.d $r21, 0x0000000000000001
    slli.d $r22, $r21, 32        # r22 = 0x0000000100000000
    
    # 测试立即数逻辑右移 srli.d (0-63位)
    li.d $r23, 0x100000000
    srli.d $r24, $r23, 16        # r24 = 0x0000000000010000
    
    # 测试立即数算术右移 srai.d (0-63位)
    li.d $r25, 0xFFFFFFFF80000000
    srai.d $r26, $r25, 16        # r26 = 0xFFFFFFFFFFFF8000 (符号扩展)
    
    # 测试大位移量 (63位)
    li.d $r23, 0x0000000000000001
    slli.d $r24, $r23, 63        # r24 = 0x8000000000000000
    
    # 测试边界位移量
    li.d $r25, 0xFFFFFFFFFFFFFFFF
    slli.d $r26, $r25, 0         # r26 = 0xFFFFFFFFFFFFFFFF (位移0)
    slli.d $r27, $r25, 1         # r27 = 0xFFFFFFFFFFFFFFFE (位移1)
    
    # 测试算术右移的符号保持
    li.d $r28, 0x8000000000000000
    srai.d $r29, $r28, 1         # r29 = 0xC000000000000000 (保持符号)
    srli.d $r30, $r28, 1         # r30 = 0x4000000000000000 (不保持符号)
    
    # 测试混合值移位
    li.d $r31, 0x123456789ABCDEF0
    li.d $r7, 4
    sll.d $r8, $r31, $r7         # r8 = 0x23456789ABCDEF00
    srl.d $r9, $r31, $r7         # r9 = 0x0123456789ABCDEF
    sra.d $r10, $r31, $r7        # r10 = 0x0123456789ABCDEF (正数，与srl相同)
    
    # 测试负数算术右移
    li.d $r12, -1
    srai.d $r13, $r12, 32        # r13 = 0xFFFFFFFFFFFFFFFF
    srli.d $r14, $r12, 32        # r14 = 0x00000000FFFFFFFF
    
    # 测试立即数边界
    li.d $r15, 0x8000000000000000
    slli.d $r16, $r15, 1         # r16 = 0x0000000000000000 (溢出后低64位为0)
    slli.d $r17, $r15, 0         # r17 = 0x8000000000000000 (无变化)
    
    # 测试寄存器移位量
    li.d $r18, 0x0000000000000001
    li.d $r19, 63
    sll.d $r20, $r18, $r19       # r20 = 0x8000000000000000
    srl.d $r21, $r18, $r19       # r21 = 0x0000000000000000
    
    # 测试最大合法立即数移位量
    li.d $r22, 0xFFFFFFFFFFFFFFFF
    slli.d $r23, $r22, 63        # r23 = 0x8000000000000000
    
    # 测试算术右移的符号位扩展
    li.d $r24, 0x8000000000000001
    srai.d $r25, $r24, 1         # r25 = 0xC000000000000000
    srai.d $r26, $r24, 2         # r26 = 0xE000000000000000
    srai.d $r27, $r24, 3         # r27 = 0xF000000000000000
    
    # 正常退出
    li.w $r11, 10
    syscall 0
