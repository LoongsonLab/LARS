# 64位内存综合测试
# 综合测试64位内存的各种操作场景
# 注意：使用32位指令分别操作64位值的低32位和高32位

.data
	test_array:
		.dword 0x1111111111111111
		.dword 0x2222222222222222
		.dword 0x3333333333333333
		.dword 0x4444444444444444
		.dword 0x5555555555555555
		.dword 0x6666666666666666
		.dword 0x7777777777777777
		.dword 0x8888888888888888
	
	large_value: .dword 0x1234567890ABCDEF
	small_value: .dword 0x0000000000000001
	negative_value: .dword 0xFFFFFFFFFFFFFFFF

.text
	# 测试1: 数组遍历和读取
	la $t0, test_array              # 数组基地址
	addi.w $t1, $zero, 0            # 循环计数器（索引）
	addi.w $t2, $zero, 8            # 数组元素大小（8字节）
	
	# 读取所有数组元素（使用32位指令分别读取低32位和高32位）
	ld.w $s0, $t0, 0                # test_array[0]的低32位
	# 预期结果: $s0 = 0x11111111 (符号扩展到64位)
	
	ld.w $s1, $t0, 4                # test_array[0]的高32位
	# 预期结果: $s1 = 0x11111111 (符号扩展)
	# 完整64位值: memory[$t0+0..7] = 0x1111111111111111
	
	# 如果系统支持ld.d指令:
	# ld.d $s0, $t0, 0               # test_array[0]
	# 预期结果: $s0 = 0x1111111111111111
	
	ld.w $s2, $t0, 8                # test_array[1]的低32位
	# 预期结果: $s2 = 0x22222222 (符号扩展)
	
	ld.w $s3, $t0, 16               # test_array[2]的低32位
	# 预期结果: $s3 = 0x33333333 (符号扩展)
	
	ld.w $s4, $t0, 24               # test_array[3]的低32位
	# 预期结果: $s4 = 0x44444444 (符号扩展)
	
	# 测试2: 修改数组元素
	lu12i.w $t4, 0xAAAAA
	ori $t4, $t4, 0xAAA             # $t4 = 0xAAAAAAAA
	st.w $t4, $t0, 0                # 修改test_array[0]的低32位
	# 预期结果: memory[$t0+0] = 0xAAAAAAAA
	
	st.w $t4, $t0, 4                # 修改高32位
	# 预期结果: memory[$t0+4] = 0xAAAAAAAA
	# 完整64位值: memory[$t0+0..7] = 0xAAAAAAAAAAAAAAAA
	
	lu12i.w $t5, 0xBBBBB
	ori $t5, $t5, 0xBBB             # $t5 = 0xBBBBBBBB
	st.w $t5, $t0, 8                # 修改test_array[1]的低32位
	# 预期结果: memory[$t0+8] = 0xBBBBBBBB
	
	st.w $t5, $t0, 12               # 修改高32位
	# 预期结果: memory[$t0+12] = 0xBBBBBBBB
	# 完整64位值: memory[$t0+8..15] = 0xBBBBBBBBBBBBBBBB
	
	# 验证修改
	ld.w $t6, $t0, 0
	# 预期结果: $t6 = 0xAAAAAAAA (符号扩展)
	ld.w $t7, $t0, 8
	# 预期结果: $t7 = 0xBBBBBBBB (符号扩展)
	
	# 测试3: 从.data段加载预定义值
	la $a0, large_value
	ld.w $a1, $a0, 0                # 加载低32位
	# 预期结果: $a1 = 0x90ABCDEF (符号扩展)
	
	ld.w $a2, $a0, 4                # 加载高32位
	# 预期结果: $a2 = 0x12345678 (符号扩展)
	# 完整64位值: memory[$a0+0..7] = 0x1234567890ABCDEF
	
	la $a3, small_value
	ld.w $a4, $a3, 0                # 加载低32位
	# 预期结果: $a4 = 0x00000001 (符号扩展)
	# 完整64位值: memory[$a3+0..7] = 0x0000000000000001
	
	la $a5, negative_value
	ld.w $a6, $a5, 0                # 加载低32位
	# 预期结果: $a6 = 0xFFFFFFFF (符号扩展为-1)
	# 完整64位值: memory[$a5+0..7] = 0xFFFFFFFFFFFFFFFF
	
	# 测试4: 栈操作（函数调用模拟）
	addi.w $sp, $sp, -64            # 分配64字节栈空间（8字节对齐）
	
	# 保存寄存器到栈
	lu12i.w $s4, 0x11111
	ori $s4, $s4, 0x111             # $s4 = 0x11111111
	st.w $s4, $sp, 0                # 保存$s4的低32位
	# 预期结果: memory[$sp+0] = 0x11111111
	
	st.w $s4, $sp, 4                # 保存高32位
	# 预期结果: memory[$sp+4] = 0x11111111
	# 完整64位值: memory[$sp+0..7] = 0x1111111111111111
	
	lu12i.w $s5, 0x22222
	ori $s5, $s5, 0x222             # $s5 = 0x22222222
	st.w $s5, $sp, 8                # 保存$s5
	# 预期结果: memory[$sp+8] = 0x22222222
	
	st.w $s5, $sp, 12               # 保存高32位
	# 预期结果: memory[$sp+12] = 0x22222222
	
	lu12i.w $s6, 0x33333
	ori $s6, $s6, 0x333             # $s6 = 0x33333333
	st.w $s6, $sp, 16               # 保存$s6
	# 预期结果: memory[$sp+16] = 0x33333333
	
	# 从栈恢复寄存器
	ld.w $s7, $sp, 0                # 恢复$s7的低32位
	# 预期结果: $s7 = 0x11111111 (符号扩展)
	
	ld.w $t8, $sp, 8                # 恢复$t8的低32位
	# 预期结果: $t8 = 0x22222222 (符号扩展)
	
	ld.w $t9, $sp, 16               # 恢复$t9的低32位
	# 预期结果: $t9 = 0x33333333 (符号扩展)
	
	addi.w $sp, $sp, 64             # 恢复栈指针
	
	# 测试5: 内存复制操作（模拟memcpy）
	la $t0, test_array
	lu12i.w $t1, 0xCCCCC
	ori $t1, $t1, 0xCCC             # $t1 = 0xCCCCCCCC
	st.w $t1, $t0, 32               # 写入test_array[4]的低32位
	# 预期结果: memory[$t0+32] = 0xCCCCCCCC
	
	st.w $t1, $t0, 36               # 写入高32位
	# 预期结果: memory[$t0+36] = 0xCCCCCCCC
	# 完整64位值: memory[$t0+32..39] = 0xCCCCCCCCCCCCCCCC
	
	ld.w $t2, $t0, 32               # 读取test_array[4]的低32位
	# 预期结果: $t2 = 0xCCCCCCCC (符号扩展)
	
	# 复制到test_array[5]
	st.w $t2, $t0, 40               # 复制到test_array[5]的低32位
	# 预期结果: memory[$t0+40] = 0xCCCCCCCC
	
	st.w $t2, $t0, 44               # 复制高32位
	# 预期结果: memory[$t0+44] = 0xCCCCCCCC
	
	ld.w $t3, $t0, 40               # 验证复制
	# 预期结果: $t3 = 0xCCCCCCCC (符号扩展)
