# LoongArch Integer Instruction Completion

## Summary

The user asked to reference `龙芯架构参考手册卷一.pdf` and complete/check base LoongArch integer instructions in `lars/loongarch/instructions/InstructionSet.java`.

## Changes Made

- Extracted the local PDF text with `pdftotext` and used section 2.2 plus appendix instruction encodings as the reference.
- Added missing base integer instructions through `CPUCFG`, including `ADDU16I.D`, `ALSL.*`, `PCADDI`, `PCADDU18I`, `PCALAU12I`, `ANDN`, `ORN`, rotate instructions, count/sign-extension/byte/bit operations, bit-field operations, `BEQZ/BNEZ`, indexed loads/stores, boundary-check loads/stores, pointer loads/stores, prefetch no-ops, barriers, LL/SC, AM* atomic memory operations, CRC/CRCC, timer reads, and `CPUCFG`.
- Corrected existing integer opcode/semantic issues for `ADDI.W`, `ADDI.D`, `LU12I.W`, `LU12I.D` compatibility alias, `LU32I.D`, `LU52I.D`, unsigned comparisons, `DIV.DU`/`MOD.D`, `SLL/SRL/SRA.D`, and branch conditions.
- Updated `lars/ProgramStatement.java` so `ONE_R_I21_TYPE` label operands are PC-relative and encode as 16 low offset bits plus 5 high offset bits.
- Updated `AGENTS.md` recent change notes.

## Validation

- Ran `make all` successfully.
- Static coverage check found no missing instructions from the selected base integer list through `CPUCFG`.
- Ran `java Lars nc a test/addi.w.asm` successfully to initialize the instruction table and assemble a sample.
- Static mask check still reports six pre-existing old floating-point conversion/move masks with 27-bit strings; these were not part of the integer instruction request.
- The command-line run emitted Java Preferences file-lock warnings in this sandboxed environment after successful assembly.

## Scope Notes

Prefetch and barrier instructions are modeled as no-ops. LL/SC and AM* atomics use a single-process simulator model rather than real multi-core cache-coherence behavior. `CPUCFG` currently returns zero for unsupported configuration words. Privileged/TLB instructions remain outside this base integer pass.
