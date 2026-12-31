#!/usr/bin/env python3
from pathlib import Path
import re, xml.etree.ElementTree as ET
from html.parser import HTMLParser
ROOT=Path(__file__).resolve().parents[1]
java=ROOT/'app/src/main/java/personal/jarvis'
count=0
def check(ok,msg):
 global count
 count+=1
 assert ok,msg
# Lexical integrity check — not a Java compiler.
def balanced_java(text):
 code=re.sub(r'//[^\n]*|/\*[\s\S]*?\*/|"(?:\\.|[^"\\])*"|\'(?:\\.|[^\'\\])*\'',lambda m:' '*(len(m.group(0))),text)
 stack=[];pairs={')':'(',']':'[','}':'{'}
 for x in code:
  if x in '([{':stack.append(x)
  elif x in ')]}':
   if not stack or stack.pop()!=pairs[x]:return False
 return not stack
for f in java.glob('*.java'):
 check(balanced_java(f.read_text()),f.name+' unbalanced source delimiters')
manifest=ET.parse(ROOT/'app/src/main/AndroidManifest.xml').getroot()
ns='{http://schemas.android.com/apk/res/android}'
for tag in ['activity','service','receiver']:
 for item in manifest.findall('application/'+tag):
  name=item.attrib[ns+'name'].split('.')[-1]
  check((java/(name+'.java')).exists(),'Manifest target missing: '+name)
for f in (ROOT/'app/src/main/res').rglob('*.xml'):
 ET.parse(f);check(True,str(f))
def values(s,name):
 return set(re.findall(r'"([a-z_]+)"',re.search(name+r'\s*=\s*Set.of\((.*?)\);',s,re.S).group(1)))
command=(java/'Command.java').read_text()
controller=(java/'Controller.java').read_text()
policy=(ROOT/'supabase/functions/jarvis/policy.mjs').read_text()
safe_java=values(command,'SKILL_SAFE')
safe_js=set(re.findall(r'"([a-z_]+)"',re.search(r'SAFE_SKILL = new Set\(\[(.*?)\]\)',policy).group(1)))
ai_java=values(controller,'AI_ACTIONS')
ai_js=safe_js|set(re.findall(r'"([a-z_]+)"',re.search(r'AI_ACTIONS = new Set\(\[(.*?)\]\)',policy).group(1)))
check(safe_java==safe_js,'Skill allowlist drift')
check(ai_java==ai_js,'AI action allowlist drift')
check(ai_java<=values(command,'TYPES'),'Undefined action type')
check({'trash_photo','delete_photo','hide_photo','call','uninstall','forget','update_memory','screen_tap','delete_skill'}<=values(command,'CONFIRM'),'Missing sensitive-action guard')
check(not ({'trash_photo','delete_photo','hide_photo','call','uninstall','forget','screen_tap','remember'}&safe_java),'Unsafe reusable skill')
sql=(ROOT/'supabase/migrations/20261231075801_jarvis_personal_cloud.sql').read_text()
for table in ('memories','skills'):
 check('alter table public.'+table+' enable row level security;' in sql,'Missing RLS: '+table)
for table in ('ai_usage','allowed_users'):
 check('alter table jarvis_private.'+table+' enable row level security;' in sql,'Missing private RLS: '+table)
check('auth.uid()' in sql and 'security invoker' in sql and 'jarvis_private.is_allowed()' in sql,'Missing user scoping')
check('extensions.vector(1024)' in sql,'Vector dimension missing')
class IDs(HTMLParser):
 def __init__(self):super().__init__();self.ids=[]
 def handle_starttag(self,tag,attrs):
  for k,v in attrs:
   if k=='id':self.ids.append(v)
html=(ROOT/'web/index.html').read_text()
parser=IDs();parser.feed(html)
check(len(parser.ids)==len(set(parser.ids)),'Duplicate HTML ids')
for x in set(re.findall(r'\$\("([^"]+)"\)',html)):
 check(x in parser.ids,'Missing HTML control '+x)
for f in java.glob('*.java'):
 check(not re.search(r'nvapi-[A-Za-z0-9_-]{16,}|sb_secret_[A-Za-z0-9_-]{16,}',f.read_text()),'Embedded private credential')
activity=(java/'MainActivity.java').read_text()
cloud=(java/'Cloud.java').read_text()
check('if(core.cloud.signedIn()){enterAssistant();' in activity and 'else loginScreen();' in activity,'Missing first-run login gate')
check('LOGIN_SCREEN=4' in activity and 'pw.setSaveEnabled(false)' in activity,'Password field should not be saved as view state')
check('core.cloudTask("sign_in",core.cloud.url(),core.cloud.publicKey()' in activity,'First-run project configuration missing')
check(cloud.index('jarvis_access') < cloud.index('applySession(session)'),'Unverified session could be persisted')
check('AndroidKeyStore' in cloud and 'AES/GCM/NoPadding' in cloud,'Missing encrypted session storage')
check('logout?scope=local' in cloud and 'cloud.logout()' in controller,'Missing server-local session logout')
check('e.status==400||e.status==401||e.status==403' in cloud,'Revoked refresh session not cleared')
voice=(java/'Voice.java').read_text()
service=(java/'AssistantService.java').read_text()
stream=(ROOT/'supabase/functions/jarvis/stream.mjs').read_text()
check('chat_stream' in cloud and 'application/x-ndjson' in cloud,'Missing streaming transport')
check('activeStream=null;if(c!=null)c.cancel();' in controller,'Stream cancellation missing')
check('VoiceTurn.plainChat' in controller and 'propose(arr,reply,false)' in controller,'Plan safety separation missing')
check('QUEUE_ADD' in voice and 'voice.end()' in controller,'Streaming phrase queue missing')
check('AcousticEchoCanceler' in service and 'VoiceTurn.shouldInterrupt' in service,'Echo-aware barge-in missing')
check('if(captured&&end)' in service and 'core.submit(full)' in service,'Final utterance routing missing')
check('if(closed||bargeCaptured)return' in service and 'endSpeechAt' in service,'Barge handoff or onset metrics missing')
check('delta?.content' in stream and 'reasoning_content' not in stream,'Relay must not expose hidden reasoning fields')
print(f'{count} structural source checks passed (not compilation)')
