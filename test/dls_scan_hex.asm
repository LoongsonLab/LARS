	# Digital Lab Sim 测试：轮询十六进制键盘，显示按键索引到两位七段数码管
	# 适用于 LARS（LoongArch），无需中断即可观察网页与应用版工具联动
	# 显示规则：左=高位十六进制字符，右=低位十六进制字符（0..F）

	# MMIO 地址
	.set	SEG_RIGHT,	0xFFFF0010		# 右七段：bit0..6 = a..g, bit7 = 点
	.set	SEG_LEFT,	0xFFFF0011		# 左七段
	.set	KBD_CTRL,	0xFFFF0012		# 键盘控制：bit0..3 行选择(1/2/4/8)，bit7=中断使能
	.set	CNT_CTRL,	0xFFFF0013		# 计数器中断开关（本例未用）
	.set	KBD_DATA,	0xFFFF0014		# 键盘数据：高4位=行(one-hot)，低4位=列(one-hot)，0=无键

	.text
	.globl	_start
_start:
	# 清屏：两个七段先熄灭
	li.d	$a0, 0				# $a0 = 0
	li.d	$t0, SEG_LEFT
	st.b	$a0, $t0, 0
	li.d	$t0, SEG_RIGHT
	st.b	$a0, $t0, 0

	# 预置 rows[4] = {1,2,4,8}
	la.pcrel	$s0, rows			# $s0 = &rows[0]

scan_loop:
	# for (i=0..3) 扫描每一行
	li.d	$s1, 0				# i = 0
for_rows:
	# 读取 rows[i]
	ld.bu	$a1, $s0, 0			# a1 = rows[i]
	# 写入到 KBD_CTRL 选择该行（如需中断可 or 0x80）
	li.d	$t1, KBD_CTRL
	st.b	$a1, $t1, 0

	# 短延时，给硬件/工具反应时间
	li.d	$t2, 3000
delay_small:
	addi.d	$t2, $t2, -1
	bnez	$t2, delay_small

	# 读取键盘数据
	li.d	$t3, KBD_DATA
	ld.bu	$a2, $t3, 0			# a2 = KBD_DATA
	beqz	$a2, no_key_this_row

	# a2 非 0：高4位=行(one-hot)，低4位=列(one-hot)
	andi	$t4, $a2, 0x0F		# t4 = 列 one-hot
	andi	$t5, $a2, 0xF0		# t5 = 行 one-hot
	srli.d	$t5, $t5, 4			# t5 -> 行 one-hot 低4位

	# one-hot 转 index（1,2,4,8 -> 0,1,2,3）
	# col_index
	li.d	$t6, 0
col_find:
	li.d	$t7, 1
	sll.d	$t7, $t7, $t6		# t7 = (1 << t6)
	beq	$t4, $t7, col_done
	addi.d	$t6, $t6, 1
	blt	$t6, 4, col_find
	# 异常：one-hot 非法，当作 0
	li.d	$t6, 0
col_done:
	# row_index
	li.d	$t8, 0
row_find:
	li.d	$t9, 1
	sll.d	$t9, $t9, $t8
	beq	$t5, $t9, row_done
	addi.d	$t8, $t8, 1
	blt	$t8, 4, row_find
	li.d	$t8, 0
row_done:
	# key_index = row_index*4 + col_index
	slli.d	$t0, $t8, 2			# t0 = row_index * 4
	add.d	$t0, $t0, $t6		# t0 = key_index (0..15)

	# 计算高/低位十六进制字符
	srli.d	$a3, $t0, 4			# hi = key_index >> 4
	andi	$a4, $t0, 0x0F		# lo = key_index & 0xF

	# 映射到七段编码
	la.pcrel	$s2, hex2seg
	add.d	$s3, $s2, $a3		# &hex2seg[hi]
	ld.bu	$a5, $s3, 0
	add.d	$s4, $s2, $a4		# &hex2seg[lo]
	ld.bu	$a6, $s4, 0

	# 输出到两位七段：左=高位，右=低位
	li.d	$t1, SEG_LEFT
	st.b	$a5, $t1, 0
	li.d	$t1, SEG_RIGHT
	st.b	$a6, $t1, 0

no_key_this_row:
	# i++，rows 指针前移
	addi.d	$s1, $s1, 1
	addi.d	$s0, $s0, 1
	blt	$s1, 4, for_rows

	# 重置 rows 指针，继续扫描
	la.pcrel	$s0, rows
	b		scan_loop

	# rows 表：{1,2,4,8}
	.data
	.align	2
rows:
	.byte	1,2,4,8

	# 十六进制字符到七段的编码表（a..g=bit0..6, 点=bit7）
	# 0,1,2,3,4,5,6,7,8,9,A,b,C,d,E,F
hex2seg:
	.byte	0x3F,0x06,0x5B,0x4F,0x66,0x6D,0x7D,0x07,0x7F,0x6F,0x77,0x7C,0x39,0x5E,0x79,0x71

