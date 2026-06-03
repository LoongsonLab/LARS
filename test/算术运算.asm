#算术运算的测试

addi.w $a0,$a0,2047  #a0 = 0x000007ff = 2047
addi.w $a1,$a1,-2048 #a1 = 0xfffff800 
add.w $a2,$a1,$a0    #a2 = 0xffffffff 
addi.w $a3,$a3,2046  #a3 = 0x000007fe = 2046
sub.w $a4,$a0,$a3    #a4 = 0x00000001 = 2047 - 2046 = 1
mul.w $a5,$a0,$a4    #a5 = 0x000007ff = 2047 * 1 = 2047
addi.w $a6,$a6,1023  #a6 = 0x000003ff = 1023
div.w $a7,$a3,$a6    #a7 = 0x00000002 = 2046 / 1023 = 2