xor $t0,$t1,$t2
#t1 = 00ff00ff
#t2 = f0f0f0f0
#t0 = f00ff00f  correct

xori $t3,$t4,255
#t4 = 0000ff0f
#t3 = 0000fff0  correct