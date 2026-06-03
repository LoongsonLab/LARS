.data
# Floating Point Representation tool test values (IEEE754 single)
# 1.0f = 0x3F800000
# 2.0f = 0x40000000
# 3.0f = 0x40400000
# 4.0f = 0x40800000
fp_vals:
    .word 0x3F800000
    .word 0x40000000
    .word 0x40400000
    .word 0x40800000

.text
    la      $t0, fp_vals

loop:
    fld.s   $f0, $t0, 0
    fld.s   $f1, $t0, 4
    fld.s   $f2, $t0, 8
    fld.s   $f3, $t0, 12
    b       loop
