"""python3 tools/users.py ISSUE_BODY RELEASES_JSON : writes the page of the number of users (Arabic, for the owner) to standard output.
GitHub only counts from the beginning, so the count at the end of each day is kept in the page itself; a day is the growth since the
day before. Phones and this file both go by UTC. --self tries it on made-up days."""
import datetime,json,re,sys
def add(days,today,now):
    """days: {date: [day, month, new]} as counted from the beginning. A count never falls; if the files were made anew it starts again."""
    old=days.get(max(days),None) if days else None
    if old and any(n<o for n,o in zip(now,old)):days={}
    days[today]=now;return {d:days[d] for d in sorted(days)[-400:]}
def grown(days,d,i):
    before=[x for x in days if x<d];return days[d][i]-(days[max(before)][i] if before else 0)
def in_month(days,m):
    now=[x for x in days if x[:7]==m];before=[x for x in days if x[:7]<m]
    return (days[max(now)][1] if now else 0)-(days[max(before)][1] if before else 0)
def page(days,down):
    today=max(days);y=str(datetime.date.fromisoformat(today)-datetime.timedelta(1));l=[x for x in sorted(days,reverse=True)[:30]];top=max([grown(days,x,0) for x in l]+[1])
    out=['## عدد مستخدمي سحاب','','| | |','|---|---|',f'| **اليوم حتى الآن** | **{grown(days,today,0)}** |',f'| أمس | {grown(days,y,0) if y in days else "—"} |',f'| هذا الشهر | {in_month(days,today[:7])} |',f'| كل من استعمله منذ بدأ العدّ | {days[today][2]} |',f'| مرات تنزيل التطبيق من GitHub | {down} |','',
        'العدد هو جوالات استعملت سحاب في ذلك اليوم، من نسخة 6.4 وما بعدها. من ثبّته ولم يفتحه لا يُحسب، ومن أعاد تثبيته يُحسب مرتين. يتجدد كل ساعة تقريبًا، واليوم يبدأ بتوقيت غرينتش.','','### آخر 30 يومًا','','| اليوم | استعملوه | أول مرة | |','|---|---|---|---|']
    out+=[f'| {x} | {grown(days,x,0)} | {grown(days,x,2)} | {"█"*round(12*grown(days,x,0)/top)} |' for x in l]
    return '\n'.join(out+['','<details><summary>للحساب</summary>','','```json',json.dumps(days),'```','</details>'])
def read(body):
    m=re.search(r'```json\s*(\{.*?\})\s*```',body,re.S);return json.loads(m[1]) if m else {}
def main(body,releases):
    r=json.load(open(releases));n={a['name']:a['download_count'] for x in r if x['tag_name']=='count' for a in x['assets']}
    down=sum(a['download_count'] for x in r for a in x['assets'] if a['name'].endswith('.apk'))
    print(page(add(read(open(body).read()),str(datetime.datetime.now(datetime.timezone.utc).date()),[n.get(k+'.txt',0) for k in ('day','month','new')]),down))
if __name__=='__main__':
    if sys.argv[1:]==['--self']:
        d={}
        for day,now in (('2026-12-30',[5,5,5]),('2026-12-30',[7,7,7]),('2026-12-31',[15,9,9]),('2027-01-01',[20,14,10]),('2027-01-02',[29,16,11])):d=add(read('```json\n'+json.dumps(d)+'\n```'),day,now)
        assert [grown(d,x,0) for x in sorted(d)]==[7,8,5,9];assert in_month(d,'2026-12')==9 and in_month(d,'2027-01')==7;assert grown(d,'2027-01-02',2)==1
        t=page(d,50);assert '| **اليوم حتى الآن** | **9** |' in t and '| أمس | 5 |' in t and read(t)==d
        assert add(d,'2027-01-03',[2,2,2])=={'2027-01-03':[2,2,2]};print('Users are counted right')
    else:main(*sys.argv[1:])
