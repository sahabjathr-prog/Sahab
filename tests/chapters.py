"""The chapters of a film, as the engine hands them on."""
import re
from pathlib import Path
src=(Path(__file__).parents[1]/'android/engine.py').read_text(encoding='utf-8')
space=dict(re=re);exec(src[src.index('CHAPTERS_KEEP='):src.index('def attempt():')],space);chapters=space['chapters']
assert chapters({})==chapters({'chapters':None})==chapters({'chapters':[{'start_time':0,'title':'All'}]})==[]
assert chapters({'chapters':[{'start_time':61.7,'title':' Two \n parts '},{'start_time':0.0,'title':'One'},{'start_time':90,'title':''},{'title':'no time'}]})==[[0,'One'],[61,'Two parts']]
assert len(chapters({'chapters':[{'start_time':i,'title':'x'*500} for i in range(900)]}))==200
print('chapters right')
space=dict(re=re);exec(src[src.index('def artist(d):'):src.index('CHAPTERS_KEEP=')],space);artist=space['artist']
assert artist({})=='' and artist({'uploader':'Home  of\nsongs'})=='Home of songs' and artist({'artists':['A','B'],'uploader':'C'})=='A, B' and artist({'artist':'X','channel':'Y'})=='X'
print('artist right')
