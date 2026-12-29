.intel_syntax noprefix
.text
start:
  mov rax, [r14+0x10]          # funcao de script em execucao
  test rax, rax
  jz out
  mov eax, [rax+0x18]          # indice do nome
  mov r8d, eax
  shr r8d, 16
  mov r9d, 0x569a250           # tabela de nomes
  mov r8, [r9+r8*8]
  movzx eax, ax
  lea r8, [r8+rax*2]
  movzx eax, word ptr [r8]
  shr eax, 6
  cmp eax, 22                  # "Update Currency Amount"
  jne out
  movabs rax, 0x4320657461647055
  cmp [r8+2], rax
  jne out
  movabs rax, 0x746e756f6d412079
  cmp [r8+16], rax
  jne out
  cmp dword ptr [rcx], 999
  jge out
  mov dword ptr [rcx], 999
out:
  .byte 0xe9
  .long 0x29fc488 - (0x471BA80 + (. - start) + 4)
