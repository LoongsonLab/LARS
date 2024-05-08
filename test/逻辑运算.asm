#首先设置$a0 = 0x0000f0f0
#首先设置$a1 = 0x00f00ff0
and $a2,$a0,$a1     #a2 = a0 and a1 = 0x000000f0
or $a3,$a0,$a1      #a3 = a0 or a1 = 0x00f0fff0
nor $a4,$a2,$a3     #a2 = a0 nor a1 = 0xff0f000f
xor $a5,$a0,$a1     #a2 = a0 xor a1 = 0x00f0ff00
andi $a6,$a0,2047   #a2 = a0 and 0x000007ff = 0x000000f0
ori $a7,$a0,2047    #a2 = a0 or 0x000007ff = 0x0000f7ff
