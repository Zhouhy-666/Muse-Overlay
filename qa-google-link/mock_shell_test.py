from pathlib import Path
import subprocess
root=Path('qa-google-link')
bash=r'D:\Program Files\Git\Git\bin\bash.exe'
pkg='com.google.android.googlequicksearchbox'
component=pkg+'/com.google.android.voiceinteraction.GsaVoiceInteractionService'
header='  mComponent='+component+'\n'
dead='  mBound=true mService=null'
healthy='  mBound=true mService=android.service.voice.IVoiceInteractionService$Stub$Proxy@abcd'
nested='    mShown=true\n    mBound=true\n    mService=android.service.voice.IVoiceInteractionSessionService$Stub$Proxy@beef'
conn='    ConnectionRecord{aa u0 CR FGS CAPS DEAD '+component+':@bb flags=0}'
mock=r'''
am(){
 case "$1" in
  get-current-user) printf '%s\n' "$MOCK_USER";;
  force-stop) printf 'STOP\n' >> "$LOG";;
  start) printf 'START\n' >> "$LOG";;
  *) return 10;;
 esac
}
settings(){ printf '%s\n' "$MOCK_SELECTED";}
dumpsys(){
 case "$1" in
  voiceinteraction) printf '%s\n' "$MOCK_VOICE";;
  activity) printf '%s\n' "$MOCK_CONN";;
  *) return 10;;
 esac
}
cmd(){ printf '%s\n' "$MOCK_LAUNCH";}
'''
# Use environment only for fake Android shell output. No real android commands.
import os
commands = {name: subprocess.check_output(['java','-cp',str(root),'com.operit.powerfix.GoogleLinkPolicyTest',name],text=True) for name in ('check','recover')}
tests=[
('dead',header+dead+'\n'+nested,conn,component,'0',pkg+'/.SearchActivity','DEAD','RESTART_REQUESTED','STOP\nSTART\n'),
('healthy',header+healthy+'\n'+nested,conn,component,'0',pkg+'/.SearchActivity','HEALTHY','HEALTHY',''),
('waiting',header+dead+'\n'+nested,'',component,'0',pkg+'/.SearchActivity','WAITING','WAITING',''),
('nested only',header+nested,conn,component,'0',pkg+'/.SearchActivity','UNKNOWN','UNKNOWN',''),
('other top-level','  mComponent=other/.Service\n'+dead,conn,component,'0',pkg+'/.SearchActivity','UNKNOWN','UNKNOWN',''),
('ambiguous top',header+dead+'\n'+healthy,conn,component,'0',pkg+'/.SearchActivity','UNKNOWN','UNKNOWN',''),
('other user',header+dead,conn,component,'10',pkg+'/.SearchActivity','NOT_GOOGLE','NOT_GOOGLE',''),
('other role',header+dead,conn,'other/.Service','0',pkg+'/.SearchActivity','NOT_GOOGLE','NOT_GOOGLE',''),
('other dead connection',header+dead,'ConnectionRecord{aa u10 CR DEAD '+component+':@bb}',component,'0',pkg+'/.SearchActivity','WAITING','WAITING',''),
('no launcher',header+dead,conn,component,'0','No activity found','DEAD','UNKNOWN',''),
]
for i,(name,voice,connection,selected,user,launch,expected,expected_recover,expected_log) in enumerate(tests):
 for mode,want in [('check',expected),('recover',expected_recover)]:
  log=root/f'operations-{i}-{mode}.txt';log.write_text('')
  # Git bash resolves relative path to cwd; no real executable called.
  env=dict(os.environ,MOCK_VOICE=voice,MOCK_CONN=connection,MOCK_SELECTED=selected,MOCK_USER=user,MOCK_LAUNCH=launch,LOG=log.as_posix())
  r=subprocess.run([bash,'-c',mock+'\n'+commands[mode]],capture_output=True,text=True,env=env)
  assert r.returncode==0 and r.stdout.strip()==want,(name,mode,r.stdout,r.stderr,r.returncode)
  assert log.read_text()==(expected_log if mode=='recover' else ''),(name,mode,log.read_text())
print('Mock shell: 20 check/recovery cases passed; only proven DEAD on explicit recovery emitted STOP + START.')
