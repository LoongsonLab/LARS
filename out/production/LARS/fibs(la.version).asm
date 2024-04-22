.data
#fib fib[12] =0
fibs: .word 0:12
size: .word 12
 .text
 #ld.w rd, rj, si12	GR[rd] = MEM[GR[rj]+sext32(si12)][31:0]
 
 st.w $t1,8
 la $t0,fibs # 加载f0初始地址到t0
 la $t5,size # 加载fib长度到t5
 ld.w $t5, ($t5) # ld.w $t5, $t5,0 # 
 li.w $t2, 1 #
 st.w $t2,$t0,0# Fibs[0] = 1 a[10] a+10*4
 st.w $t2,$t0,4# Fibs[1] = 1 fibs[3]
 addi.w $t1, $t5, -2 # $t1 = $t5(size) - 2 ਖ਼$t1֢ԅ counter
loop: 
 ld.w $t3,$t0,0  # $t3 = Fibs[n] 
 ld.w $t4,$t0,4 # $t4 = Fibs[n+1]
 add.w $t2, $t3, $t4 # $t2 = Fibs[n] + Fibs[n+1]
 st.w $t2, $t0,8 # Store Fibs[n+2] = Fibs[n] + Fibs[n+1]
 addi.w $t0, $t0, 4 # ਖ਼Fibጱ baseے࣎ࣈӞӻ word
 addi.w $t1, $t1, -1 # counter -1 
 bgtz $t1, loop # counterӧԅᵭڞ jumpک loop҅ᖀᖅ஗ሾ
 la $a0, fibs # փ݇اٴ॓ғload fibsහᕟ࣎ࣈ҅ਂනࣁ $a0Ӿ
 add.w $a1, $zero, $t5 # փ݇اٴ॓ғ$a1 = $t5
 b print # call ᬦᑕprint 
 
exit:
 li.w $a7, 10 # $v0 = 10
 syscall 0
 # printᬌڊᬦᑕ
 .data
space:.ascii " " # ᬌڊහਁጱᳵᵍ
head: .ascii "The Fibonacci numbers are:\n"
 .text
print:
 add.w $t0, $zero, $a0 # $t0 = $a0(Fibsහᕟጱ base࣎ࣈ )
 add.w $t1, $zero, $a1 # $t1 = $a1 ֢ԅcounter
 la $a7, head # load ᬌڊਁᒧጱ࣎ࣈ҅ਂනࣁ$a0Ӿ
 li.w $a7, 4 # $v0 = 4
 syscall 0
#஗ሾ୏ত 
out: 
 ld.w $a0, $t0,0 
 li.w $a7, 1 
 syscall 0
 la $a0, space 
 li.w $a7, 4 
 syscall 0
 addi.w $t0, $t0, 4 # ݸ࣎ࣈᑏӞӻword
 addi.w $t1, $t1, -1 # counter - 1
 bgtz $t1, out # counterӧԅᵭڞ jumpک out҅ᖀᖅ஗ሾ
 b exit

