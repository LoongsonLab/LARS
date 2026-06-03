addi.d $t0,$t0,-1

addi.w $t0, $t0, 10          # $t4 = 100 + 50 = 150

addi.d $t0,$t0,100
addi.d $t0,$t0,-100

addi.d $a0,$a0,2047
#addi.w $a1,$a1,2048
addi.d $a2,$a2,-2048
#addi.w $t0,$t0,1000000000

#Tokenlist :<OPERATOR addi.w> <REGISTER_NAME ><REGISTER_NAME><integer_8U>
