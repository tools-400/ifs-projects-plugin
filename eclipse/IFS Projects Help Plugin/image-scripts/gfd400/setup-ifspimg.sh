#!/QOpenSys/pkgs/bin/bash
# Test data for the image scripts in this folder: library IFSPIMG and IFS project /tmp/ifspimg.
# Run it on the IBM i, where neither exists, e.g.: ssh <host> '/QOpenSys/pkgs/bin/bash -s' < setup-ifspimg.sh
# The rows of the export preview follow the order, in which the files are created here.
# Remove with: system "DLTLIB IFSPIMG"; rm -r /tmp/ifspimg
set -e
SYS=/QOpenSys/usr/bin/system
MBR=/tmp/ifspimg-mbr

$SYS "CRTLIB LIB(IFSPIMG) TEXT('Demo library')"
$SYS "CRTSRCPF FILE(IFSPIMG/QRPGLESRC) RCDLEN(112) CCSID(1141) TEXT('RPG sources')"
$SYS "CRTSRCPF FILE(IFSPIMG/QCPYSRC) RCDLEN(112) CCSID(1141) TEXT('Copybooks')"
$SYS "CRTSRCPF FILE(IFSPIMG/QCLLESRC) RCDLEN(112) CCSID(1141) TEXT('CL sources')"

mkdir -p $MBR
cat > $MBR/hello.txt <<'EOF'
**free
ctl-opt dftactgrp(*no);
/copy QCPYSRC,CONSTS
dsply GREETING;
*inlr = *on;
EOF
cat > $MBR/orders.txt <<'EOF'
**free
ctl-opt dftactgrp(*no);
/copy QCPYSRC,CONSTS
/copy QCPYSRC,ORDERDS
dcl-ds order likeds(order_t);
exec sql declare c1 cursor for select * from orders;
*inlr = *on;
EOF
cat > $MBR/consts.txt <<'EOF'
**free
dcl-c GREETING 'Hello from IFS Projects';
EOF
cat > $MBR/start.txt <<'EOF'
PGM
  CALL PGM(HELLO)
ENDPGM
EOF
for f in $MBR/*.txt; do setccsid 1208 "$f"; done

add() { # file member type text stmf
  $SYS "ADDPFM FILE(IFSPIMG/$1) MBR($2) SRCTYPE($3) TEXT('$4')"
  $SYS "CPYFRMSTMF FROMSTMF('$MBR/$5') TOMBR('/QSYS.LIB/IFSPIMG.LIB/$1.FILE/$2.MBR') MBROPT(*REPLACE)"
}
add QRPGLESRC HELLO RPGLE 'Say hello' hello.txt
add QRPGLESRC ORDERS SQLRPGLE 'List open orders' orders.txt
add QCPYSRC CONSTS RPGLE 'Constants' consts.txt
add QCLLESRC START CLLE 'Start the demo' start.txt
rm -r $MBR

P=/tmp/ifspimg
mkdir -p $P/qrpglesrc $P/qcpysrc $P/qcllesrc
cat > $P/iproj.json <<'EOF'
{
  "description": "Demo project",
  "objlib": "IFSPIMG",
  "curlib": "IFSPIMG",
  "includePath": ["qcpysrc"],
  "buildCommand": "makei build",
  "compileCommand": "makei compile -f {filename}"
}
EOF
cat > $P/qrpglesrc/hello.pgm.rpgle <<'EOF'
**free
//%METADATA
// %TEXT Say hello
//%EMETADATA
ctl-opt dftactgrp(*no);
/copy 'qcpysrc/consts.rpgleinc'
dsply GREETING;
*inlr = *on;
EOF
cat > $P/qrpglesrc/orders.pgm.sqlrpgle <<'EOF'
**free
//%METADATA
// %TEXT List open orders
//%EMETADATA
ctl-opt dftactgrp(*no);
/copy 'qcpysrc/consts.rpgleinc'
exec sql declare c1 cursor for select * from orders;
*inlr = *on;
EOF
cat > $P/qrpglesrc/report.pgm.rpgle <<'EOF'
**free
//%METADATA
// %TEXT Print the report
//%EMETADATA
ctl-opt dftactgrp(*no);
dsply 'Report';
*inlr = *on;
EOF
cat > $P/qrpglesrc/print_invoices.pgm.rpgle <<'EOF'
**free
//%METADATA
// %TEXT Print the invoices
//%EMETADATA
ctl-opt dftactgrp(*no);
dsply 'Invoices';
*inlr = *on;
EOF
cat > $P/qcpysrc/consts.rpgleinc <<'EOF'
**free
//%METADATA
// %TEXT Constants
//%EMETADATA
dcl-c GREETING 'Hello from IFS Projects';
EOF
cat > $P/qcllesrc/start.pgm.clle <<'EOF'
/*%METADATA                                                     */
/* %TEXT Start the demo                                         */
/*%EMETADATA                                                    */
PGM
  CALL PGM(HELLO)
ENDPGM
EOF
cat > $P/README.md <<'EOF'
# Demo project
EOF
find $P -type f -exec setccsid 1208 {} \;
echo done
