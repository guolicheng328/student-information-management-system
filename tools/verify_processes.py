"""Run packaged CLI and independently reopen Derby without touching original Project 1 files."""
import json
import subprocess
import tempfile
from datetime import date
from pathlib import Path

root=Path(__file__).resolve().parents[1]
run=Path(tempfile.mkdtemp(prefix="process-",dir=root/"target"))
db=run/"db"
jar=root/"target/student-information-system.jar"
proof=root/"verification/processes"
proof.mkdir(exist_ok=True)
checks=[]
def command(name,args,input_text=None,success=True):
    args=args[:1]+["-Dfile.encoding=UTF-8","-Dstdout.encoding=UTF-8","-Dstderr.encoding=UTF-8","-Dsims.debug=true"]+args[1:]
    result=subprocess.run(args,cwd=root,input=input_text,encoding="utf-8",errors="replace",capture_output=True,timeout=45)
    evidence=(result.stdout+result.stderr).replace(str(root),"<PROJECT>")
    (proof/(name+".txt")).write_text(evidence,encoding="utf-8")
    assert (result.returncode==0)==success,(name,result.returncode,result.stdout,result.stderr)
    checks.append(name)
    return result
command("init",["java",f"-Dsims.db={db}","-jar",str(jar),"init"])
command("migrate",["java",f"-Dsims.db={db}","-jar",str(jar),"migrate","sample-csv"])
command("reject-repeat-import",["java",f"-Dsims.db={db}","-jar",str(jar),"migrate","sample-csv"],success=False)
classpath=str(jar)+";"+str(root/"target/smoke")
command("write",["java","-cp",classpath,"Project2ProcessProbe",str(db),"update"])
command("restart-read",["java","-cp",classpath,"Project2ProcessProbe",str(db),"read"])
command("cui-eof",["java",f"-Dsims.db={db}","-Dsims.storage=derby","-jar",str(jar),"cui"],input_text="")
command("cui-normal-exit",["java",f"-Dsims.data.dir={run/'csv'}","-jar",str(jar),"cui"],input_text="0\n")
(proof/"results.json").write_text(json.dumps({"date":date.today().isoformat(),"checks":checks,"test_database":db.relative_to(root).as_posix()},ensure_ascii=False,indent=2),encoding="utf-8")
print("PASS independent-process checks:",len(checks))
