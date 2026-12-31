#!/usr/bin/env python3
"""Build-time asset preparation; no account or API key required.
Run from the project or specify --archive for an already downloaded trusted copy.
"""
from pathlib import Path, PurePosixPath
import argparse, hashlib, shutil, tempfile, urllib.request, zipfile
BASE=Path(__file__).resolve().parents[1]
TARGET=BASE/'app/src/main/assets/wake-model'
NAME='vosk-model-small-en-us-0.15'
URL='https://alphacephei.com/vosk/models/'+NAME+'.zip'
p=argparse.ArgumentParser()
p.add_argument('--archive',type=Path)
p.add_argument('--sha256',help='Optional SHA256 obtained from a trusted source')
args=p.parse_args()
if (TARGET/'am/final.mdl').is_file():
 print('Wake asset already present');raise SystemExit(0)
with tempfile.TemporaryDirectory() as td:
 temp=Path(td);archive=args.archive or temp/(NAME+'.zip')
 if not args.archive:
  with urllib.request.urlopen(URL,timeout=60) as response, archive.open('wb') as out:
   n=0
   while chunk:=response.read(1024*1024):
    n+=len(chunk)
    if n>100_000_000:raise RuntimeError('Unexpected archive size')
    out.write(chunk)
 digest=hashlib.sha256(archive.read_bytes()).hexdigest()
 if args.sha256 and args.sha256.lower()!=digest:raise RuntimeError('SHA256 mismatch')
 extract=temp/'extract';extract.mkdir()
 with zipfile.ZipFile(archive) as z:
  total=0
  for item in z.infolist():
   name=PurePosixPath(item.filename)
   if name.is_absolute() or '..' in name.parts or not name.parts or name.parts[0]!=NAME or '\\' in item.filename:
    raise RuntimeError('Unexpected archive entry')
   if (item.external_attr>>16)&0o170000==0o120000:raise RuntimeError('Symlinks not allowed')
   total+=item.file_size
   if total>250_000_000:raise RuntimeError('Unexpected extracted size')
  z.extractall(extract)
 model=extract/NAME
 if not (model/'am/final.mdl').is_file():raise RuntimeError('Invalid wake model structure')
 if TARGET.exists():raise RuntimeError('Existing incomplete wake-model directory; review it before replacing')
 shutil.copytree(model,TARGET)
 print('Wake asset prepared. Archive SHA256:',digest)
