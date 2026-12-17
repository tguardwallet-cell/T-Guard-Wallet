import sys, hashlib
from cryptography.hazmat.primitives.asymmetric import ec, utils
from cryptography.hazmat.primitives import hashes
RC=[0x0000000000000001,0x0000000000008082,0x800000000000808a,0x8000000080008000,0x000000000000808b,0x0000000080000001,0x8000000080008081,0x8000000000008009,0x000000000000008a,0x0000000000000088,0x0000000080008009,0x000000008000000a,0x000000008000808b,0x800000000000008b,0x8000000000008089,0x8000000000008003,0x8000000000008002,0x8000000000000080,0x000000000000800a,0x800000008000000a,0x8000000080008081,0x8000000000008080,0x0000000080000001,0x8000000080008008]
R=[[0,36,3,41,18],[1,44,10,45,2],[62,6,43,15,61],[28,55,25,21,56],[27,20,39,8,14]]
M=(1<<64)-1
rot=lambda x,n:((x<<n)|(x>>(64-n)))&M if n else x
def kf(A):
    for rc in RC:
        C=[A[x][0]^A[x][1]^A[x][2]^A[x][3]^A[x][4] for x in range(5)]
        D=[C[(x-1)%5]^rot(C[(x+1)%5],1) for x in range(5)]
        A=[[A[x][y]^D[x] for y in range(5)] for x in range(5)]
        B=[[0]*5 for _ in range(5)]
        for x in range(5):
            for y in range(5): B[y][(2*x+3*y)%5]=rot(A[x][y],R[x][y])
        A=[[B[x][y]^((~B[(x+1)%5][y])&B[(x+2)%5][y]) for y in range(5)] for x in range(5)]
        A[0][0]^=rc
    return A
def keccak(m):
    rate=136; m=bytearray(m); m.append(1)
    while len(m)%rate: m.append(0)
    m[-1]|=0x80
    A=[[0]*5 for _ in range(5)]
    for off in range(0,len(m),rate):
        for i in range(rate//8): A[i%5][i//5]^=int.from_bytes(m[off+i*8:off+i*8+8],'little')
        A=kf(A)
    return b''.join(A[i%5][i//5].to_bytes(8,'little') for i in range(4))
ALPHA='123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz'
def b58c(p):
    f=p+hashlib.sha256(hashlib.sha256(p).digest()).digest()[:4]; n=int.from_bytes(f,'big'); s=''
    while n: n,r=divmod(n,58); s=ALPHA[r]+s
    return '1'*(len(f)-len(f.lstrip(b'\0')))+s
N=0xfffffffffffffffffffffffffffffffebaaedce6af48a03bbfd25e8cd0364141
key=ec.derive_private_key(0x1234567890abcdef1234567890abcdef1234567890abcdef1234567890abcdef, ec.SECP256K1())
nums=key.public_key().public_numbers(); pub=nums.x.to_bytes(32,'big')+nums.y.to_bytes(32,'big')
addr=b58c(b'\x41'+keccak(pub)[12:])
if sys.argv[1]=='addr': print(addr); sys.exit()
msg=sys.argv[2].replace('{ADDR}',addr).encode()
h=keccak(b'\x19TRON Signed Message:\n'+str(len(msg)).encode()+msg)
r,s=utils.decode_dss_signature(key.sign(h, ec.ECDSA(utils.Prehashed(hashes.SHA256()))))
if s>N//2: s=N-s
print(addr, (r.to_bytes(32,'big')+s.to_bytes(32,'big')).hex())
