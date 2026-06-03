# 64位寄存器边界值测试
# 测试64位值的边界情况和特殊值

.text
	# 测试1: 最大64位无符号数 (0xFFFFFFFFFFFFFFFF = 2^64 - 1)
	lu12i.w $t0, 0xFFFFF
	ori $t0, $t0, 0xFFF              # 低32位: 0xFFFFFFFF
	# 构造高32位也是0xFFFFFFFF需要更多指令，这里先测试低32位
	# 预期结果: $t0 = 0x00000000FFFFFFFF (符号扩展到64位)
	# 完整64位全1需要额外指令设置高32位
	
	# 测试2: 最大64位有符号数 (0x7FFFFFFFFFFFFFFF = 2^63 - 1)
	lu12i.w $t1, 0x7FFFF
	ori $t1, $t1, 0xFFF              # 低32位: 0x7FFFFFFF
	# 预期结果: $t1 = 0x000000007FFFFFFF (符号扩展到64位)
	
	# 测试3: 最小64位有符号数 (0x8000000000000000 = -2^63)
	lu12i.w $t2, 0x80000
	ori $t2, $t2, 0x000              # 低32位: 0x80000000
	# 预期结果: $t2 = 0xFFFFFFFF80000000 (符号扩展到64位，表示负数)
	
	# 测试4: -1的补码表示 (0xFFFFFFFFFFFFFFFF)
	lu12i.w $t3, 0xFFFFF
	ori $t3, $t3, 0xFFF              # 低32位: 0xFFFFFFFF
	# 预期结果: $t3 = 0xFFFFFFFFFFFFFFFF (符号扩展到64位，表示-1)
	
	# 测试5: 测试32位边界值扩展到64位
	addi.w $t4, $zero, 0x7FFFFFFF    # 最大32位有符号数
	# 预期结果: $t4 = 0x000000007FFFFFFF (符号扩展到64位)
	
	addi.w $t5, $zero, 0x80000000    # 最小32位有符号数
	# 预期结果: $t5 = 0xFFFFFFFF80000000 (符号扩展到64位)
	
	# 测试6: 测试特殊位模式
	# 低32位全1，高32位全0 (0x00000000FFFFFFFF)
	lu12i.w $t6, 0xFFFFF
	ori $t6, $t6, 0xFFF              # $t6 = 0xFFFFFFFF
	# 预期结果: $t6 = 0xFFFFFFFFFFFFFFFF (符号扩展后，实际是-1)
	# 要得到0x00000000FFFFFFFF，需要清除符号扩展，可能需要额外指令
	
	# 高32位全1，低32位全0 (0xFFFFFFFF00000000)
	addi.w $t7, $zero, 0             # 低32位为0
	# 要设置高32位需要额外指令
	# 预期结果: $t7 = 0x0000000000000000 (当前只有低32位)
	
	# 测试7: 测试交替位模式
	# 构造 0xAAAAAAAA (低32位)
	lu12i.w $s0, 0xAAAAA
	ori $s0, $s0, 0xAAA              # $s0 = 0xAAAAAAAA
	# 预期结果: $s0 = 0xFFFFFFFFAAAAAAAB (符号扩展，实际是负数)
	
	# 构造 0x55555555 (低32位)
	lu12i.w $s1, 0x55555
	ori $s1, $s1, 0x555              # $s1 = 0x55555555
	# 预期结果: $s1 = 0x0000000055555555 (符号扩展到64位)
	
	# 测试8: 测试全0和全1
	addi.w $s2, $zero, 0             # 全0
	# 预期结果: $s2 = 0x0000000000000000
	
	lu12i.w $s3, 0xFFFFF
	ori $s3, $s3, 0xFFF              # 全1 (低32位)
	# 预期结果: $s3 = 0xFFFFFFFFFFFFFFFF (符号扩展到64位，表示-1)
	
	# 测试9: 测试单个位设置
	addi.w $s4, $zero, 1             # 最低位为1
	# 预期结果: $s4 = 0x0000000000000001
	
	lu12i.w $s5, 0x80000
	ori $s5, $s5, 0x000              # 最高位为1 (在32位中)
	# 预期结果: $s5 = 0xFFFFFFFF80000000 (符号扩展到64位)
	
	# 测试10: 测试中间位设置
	# 第32位为1需要64位操作，这里测试32位内的位设置
	lu12i.w $s6, 0x00001
	ori $s6, $s6, 0x000
	slli.w $s6, $s6, 16              # 左移16位，设置中间位
	# 预期结果: $s6 = 0x0000000000010000 (符号扩展到64位)
