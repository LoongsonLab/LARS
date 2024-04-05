.data
    message: .ascii "hello world"
     
 .text
    mian:
    	addi.w $a7,$zero,4

    	syscall $zero
    	