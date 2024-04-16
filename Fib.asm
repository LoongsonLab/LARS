# 用t0 t1存储 结果放在 t2 然后循环


#for (int i=0;i<n;i++) f2=f0+f1 f0=f1 f2=f0
.data
	number1:.word 1
.text

.globl main


main:

    # 初始化第一个斐波那契数为1   
    addi.w $t0, $zero, 1

    # 初始化第二个斐波那契数为1
    addi.w $t1, $zero, 1
    
    # 初始化计数器为0
    addi.w $t4,$zero,7
    addi.w  $t3, $zero,0 
    #每次t3++ 然后和4相等就退出
    

loop:
    bgt $t3,$t4,5
    add.w $t2,$t0,$t1
    addi.w $t0,$t1,0
    addi.w $t1,$t2 0
    addi.w $t3, $t3, 1
    b loop

out:
    # 输出结果
    addi.w $a7,$zero,  1
    add.w $a0,$zero, $t2
    syscall 0
	
    #break 100
    
    
    
    #஗ሾ୏ত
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
 li $v0, 4 # $v0 = 4
 syscall 0
#஗ሾ୏ত 
out: 
 ld.w $a0, $t0,0 
 li.w $v0, 1 
 syscall 0
 la $a0, space 
 li.w $v0, 4 
 syscall 0
 addi.w $t0, $t0, 4 # ݸ࣎ࣈᑏӞӻword
 addi.w $t1, $t1, -1 # counter - 1
 bgtz $t1, out # counterӧԅᵭڞ jumpک out҅ᖀᖅ஗ሾ
 jr $ra # return

