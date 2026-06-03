# 64位内存基本读写测试
# 测试64位双字的内存读写操作
# 注意：如果系统支持ld.d/st.d指令，使用它们；否则使用ld.w/st.w分别操作低32位和高32位

.data
	array64:
		.dword 0:4                  # 分配4个64位双字空间（32字节）
	value1: .dword 0x1234567890ABCDEF
	value2: .dword 0xFEDCBA0987654321
	value3: .dword 0x0000000000000000
	value4: .dword 0xFFFFFFFFFFFFFFFF

.text
	# 测试1: 加载数组基地址
	la $t0, array64                 # 获取数组基地址
	# 预期结果: $t0 = array64的地址（8字节对齐）
	
	# 测试2: 使用32位指令存储64位值（分别存储低32位和高32位）
	# 存储 0x1234567890ABCDEF 到 array64[0]
	# 低32位: 0x90ABCDEF, 高32位: 0x12345678
	lu12i.w $t1, 0x90ABC
	ori $t1, $t1, 0xDEF              # $t1 = 0x90ABCDEF (低32位)
	st.w $t1, $t0, 0                 # 存储低32位到 memory[$t0+0]
	# 预期结果: memory[$t0+0] = 0x90ABCDEF
	
	lu12i.w $t2, 0x12345
	ori $t2, $t2, 0x678              # $t2 = 0x12345678 (高32位)
	st.w $t2, $t0, 4                 # 存储高32位到 memory[$t0+4]
	# 预期结果: memory[$t0+4] = 0x12345678
	# 完整64位值: memory[$t0+0..7] = 0x1234567890ABCDEF
	
	# 测试3: 从内存加载64位值（分别加载低32位和高32位）
	ld.w $t3, $t0, 0                 # 加载低32位
	# 预期结果: $t3 = 0x90ABCDEF (符号扩展到64位: 0xFFFFFFFF90ABCDEF)
	
	ld.w $t4, $t0, 4                 # 加载高32位
	# 预期结果: $t4 = 0x12345678 (符号扩展到64位: 0x0000000012345678)
	
	# 如果系统支持ld.d指令，可以直接加载:
	# ld.d $t2, $t0, 0                # 从array64[0]加载完整64位
	# 预期结果: $t2 = 0x1234567890ABCDEF
	
	# 测试4: 测试多个64位值的存储和加载
	# 存储 0xFEDCBA0987654321 到 array64[1] (偏移8字节)
	lu12i.w $t5, 0x87654
	ori $t5, $t5, 0x321              # 低32位: 0x87654321
	st.w $t5, $t0, 8                 # 存储低32位
	# 预期结果: memory[$t0+8] = 0x87654321
	
	lu12i.w $t6, 0xFEDCB
	ori $t6, $t6, 0xA09              # 高32位: 0xFEDCBA09
	st.w $t6, $t0, 12                # 存储高32位
	# 预期结果: memory[$t0+12] = 0xFEDCBA09
	# 完整64位值: memory[$t0+8..15] = 0xFEDCBA0987654321
	
	# 测试5: 测试最大64位值 (0xFFFFFFFFFFFFFFFF)
	lu12i.w $t7, 0xFFFFF
	ori $t7, $t7, 0xFFF              # 低32位: 0xFFFFFFFF
	st.w $t7, $t0, 16                # 存储到array64[2]
	# 预期结果: memory[$t0+16] = 0xFFFFFFFF
	
	st.w $t7, $t0, 20                # 高32位也是0xFFFFFFFF
	# 预期结果: memory[$t0+20] = 0xFFFFFFFF
	# 完整64位值: memory[$t0+16..23] = 0xFFFFFFFFFFFFFFFF
	
	# 测试6: 测试最小64位值（0）
	addi.w $s0, $zero, 0
	st.w $s0, $t0, 24                # 存储0到array64[3]
	# 预期结果: memory[$t0+24] = 0x00000000
	
	st.w $s0, $t0, 28                # 高32位也是0
	# 预期结果: memory[$t0+28] = 0x00000000
	# 完整64位值: memory[$t0+24..31] = 0x0000000000000000
	
	# 测试7: 测试从.data段加载预定义的64位值
	la $s1, value1
	ld.w $s2, $s1, 0                 # 加载value1的低32位
	# 预期结果: $s2 = 0x90ABCDEF (符号扩展)
	
	ld.w $s3, $s1, 4                 # 加载value1的高32位
	# 预期结果: $s3 = 0x12345678 (符号扩展)
	# 如果支持ld.d: ld.d $s2, $s1, 0 应得到 0x1234567890ABCDEF
	
	# 测试8: 测试内存覆盖
	lu12i.w $s4, 0xAAAAA
	ori $s4, $s4, 0xAAA
	slli.w $s4, $s4, 12
	ori $s4, $s4, 0xAAA              # $s4 = 0xAAAAAAAA (低32位)
	st.w $s4, $t0, 0                 # 覆盖array64[0]的低32位
	# 预期结果: memory[$t0+0] = 0xAAAAAAAA
	
	st.w $s4, $t0, 4                 # 覆盖高32位
	# 预期结果: memory[$t0+4] = 0xAAAAAAAA
	# 完整64位值: memory[$t0+0..7] = 0xAAAAAAAAAAAAAAAA
