"""Speaks to a site the way a real browser does. Some sites look at the first words of a connection (TLS, HTTP/2), see that
no browser is speaking, and refuse; yt-dlp then asks for "impersonation". libcurl-impersonate does it; it is reached here
directly, so nothing has to be built for our Python. A phone without the library (32-bit) goes on as before."""
import ctypes,io,math,os,re,threading,urllib.parse,urllib.request
from email.message import Message
from urllib.parse import urljoin,urlparse
import certifi
from yt_dlp.networking._helper import get_redirect_method
from yt_dlp.networking.common import Features,Response,register_preference,register_rh
from yt_dlp.networking.exceptions import CertificateVerifyError,HTTPError,IncompleteRead,ProxyError,SSLError,TransportError
from yt_dlp.networking.impersonate import ImpersonateRequestHandler,ImpersonateTarget
from yt_dlp.utils.networking import select_proxy

PATH=os.environ.get('SAHAB_CURL') or os.path.normpath(os.path.join(os.environ.get('PYTHONHOME') or '/none','../../browser/curl.so'))
C=ctypes.CDLL(PATH)
void,char,long,big=ctypes.c_void_p,ctypes.c_char_p,ctypes.c_long,ctypes.c_longlong
class Msg(ctypes.Structure):_fields_=[('msg',ctypes.c_int),('easy',void),('result',void)]
for name,back,args in (('curl_easy_init',void,()),('curl_easy_cleanup',None,(void,)),('curl_easy_impersonate',ctypes.c_int,(void,char,ctypes.c_int)),('curl_easy_strerror',char,(ctypes.c_int,)),
    ('curl_slist_append',void,(void,char)),('curl_slist_free_all',None,(void,)),('curl_multi_init',void,()),('curl_multi_cleanup',ctypes.c_int,(void,)),('curl_multi_add_handle',ctypes.c_int,(void,void)),
    ('curl_multi_remove_handle',ctypes.c_int,(void,void)),('curl_multi_perform',ctypes.c_int,(void,void)),('curl_multi_poll',ctypes.c_int,(void,void,ctypes.c_uint,ctypes.c_int,void)),
    ('curl_multi_info_read',ctypes.POINTER(Msg),(void,void)),('curl_global_init',ctypes.c_int,(long,))):
    f=getattr(C,name);f.restype=back;f.argtypes=args
C.curl_easy_setopt.restype=C.curl_easy_getinfo.restype=ctypes.c_int
TAKE=ctypes.CFUNCTYPE(ctypes.c_size_t,void,ctypes.c_size_t,ctypes.c_size_t,void)
C.curl_global_init(3)
URL,PROXY,HEADERS,CAINFO,METHOD,NOPROXY,PROXY_CA,BODY,ENCODING,FACE=10002,10004,10023,10065,10036,10177,10246,10015,10102,10062
NOBODY,FOLLOW,VERIFY,VERIFY_HOST,NOSIGNAL,SLOW,SLOW_TIME,CONNECT_MS,TUNNEL,PROXY_VERIFY,PROXY_HOST,QUIET,HTTP=44,52,64,81,99,19,20,156,61,248,249,265,84
WRITE,HEAD,BODY_SIZE=20011,20079,30120
CODE=0x200002
# the ones this library knows; the first that fits is taken
BROWSERS={'chrome152_macos':('chrome','152','macos','26'),'chrome146':('chrome','146','macos','26'),'chrome142':('chrome','142','macos','26'),'safari270':('safari','27.0','macos','27'),'safari260':('safari','26.0','macos','26'),
    'firefox155':('firefox','155','windows','10'),'firefox147':('firefox','147','macos','26'),'chrome99':('chrome','99','windows','10'),'edge101':('edge','101','windows','10'),'safari270_ios':('safari','27.0','ios','27.0'),'chrome131_android':('chrome','131','android','14')}
def known():
    e=C.curl_easy_init()
    try:return {ImpersonateTarget(*t):n for n,t in BROWSERS.items() if C.curl_easy_impersonate(e,n.encode(),1)==0}
    finally:C.curl_easy_cleanup(e)
mine=threading.local()
class Lines:
    """One after another over the connections of this thread."""
    def __init__(self):self.multi=C.curl_multi_init()
    def __del__(self):
        if self.multi and C:C.curl_multi_cleanup(self.multi)
class Wire(io.RawIOBase):
    """One answer, taken from the net only as fast as it is read."""
    def __init__(self,url,method,headers,data,browser,timeout,verify,proxy,no,face):
        super().__init__();self.data=bytearray();self.head=[];self.reason='';self.error=None;self.told=self.done=False;self.bytes_read=0;self.list=None;self.timeout=timeout
        if not hasattr(mine,'lines'):mine.lines=Lines()
        self.lines=mine.lines;e=self.easy=C.curl_easy_init()
        if C.curl_easy_impersonate(e,browser.encode(),1):raise TransportError(f'{browser} is not known')
        # «cancel» may come while curl is calling us, where Python would swallow it: it is kept and goes on in step()
        self.raised=None
        def safe(f):
            def g(p,a,n,_):
                try:return f(p,a,n)
                except BaseException as e:self.raised=e;return 0
            return g
        @safe
        def body(p,a,n):self.told=True;self.data+=ctypes.string_at(p,a*n);return a*n
        @safe
        def head(p,a,n):
            l=ctypes.string_at(p,a*n).decode('iso-8859-1').strip('\r\n')
            if re.match(r'HTTP/[\d.]+ \d',l):self.head=[];self.reason=l.split(' ',2)[2] if l.count(' ')>1 else ''
            elif ':' in l and not l.startswith(' '):k,_,v=l.partition(':');self.head.append((k.strip(),v.strip()))
            elif not l and self.code()>=200:self.told=True
            return a*n
        self.keep=(TAKE(body),TAKE(head));self.set(WRITE,self.keep[0]);self.set(HEAD,self.keep[1])
        self.set(URL,url);self.set(FOLLOW,0);self.set(ENCODING,'gzip, deflate, br, zstd');
        if url.startswith('http:'):self.set(HTTP,2) # 1.1: the library would ask to go over to HTTP/2, which no browser does
        self.set(NOSIGNAL,1);self.set(CAINFO,os.environ.get('SAHAB_CA') or certifi.where());self.set(SLOW,1);self.set(SLOW_TIME,math.ceil(timeout));self.set(CONNECT_MS,int(timeout*1000));self.set(QUIET,1)
        if not verify:self.set(VERIFY,0);self.set(VERIFY_HOST,0)
        if no:self.set(NOPROXY,no)
        if proxy:
            self.set(PROXY,proxy);self.set(PROXY_CA,certifi.where())
            if url.startswith('https'):self.set(TUNNEL,1)
            if not verify:self.set(PROXY_VERIFY,0);self.set(PROXY_HOST,0)
        if face:self.set(FACE,face)
        if data is not None:self.body=data;self.set(BODY_SIZE,big(len(data)));self.set(BODY,ctypes.cast(ctypes.c_char_p(data),void))
        if method=='HEAD':self.set(NOBODY,1)
        elif method!=('GET' if data is None else 'POST'):self.set(METHOD,method)
        # "Name;" is how curl is told of an empty one
        for k,v in headers.items():self.list=C.curl_slist_append(self.list,(f'{k}: {v}' if str(v) else f'{k};').encode('utf-8'))
        if self.list:self.set(HEADERS,void(self.list))
        C.curl_multi_add_handle(self.lines.multi,e)
    def set(self,k,v):
        if isinstance(v,int):v=long(v)
        elif isinstance(v,str):v=char(v.encode())
        r=C.curl_easy_setopt(void(self.easy),ctypes.c_int(k),v)
        if r and k not in (ENCODING,QUIET):raise TransportError(f'curl option {k}: {r}')
    def code(self):
        n=long();C.curl_easy_getinfo(void(self.easy),ctypes.c_int(CODE),ctypes.byref(n));return n.value
    def step(self,wait):
        n=ctypes.c_int()
        if wait:C.curl_multi_poll(self.lines.multi,None,0,500,None)
        r=C.curl_multi_perform(self.lines.multi,ctypes.byref(n))
        if r:raise TransportError(f'curl multi {r}')
        while m:=C.curl_multi_info_read(self.lines.multi,ctypes.byref(n)):
            w=OPEN.get(m.contents.easy)
            if w and m.contents.msg==1:w.end((m.contents.result or 0)&0xffffffff)
        if self.raised:raise self.raised
        if self.error==23:self.fail()
    def end(self,code):
        self.done=self.told=True;names={k.lower() for k,_ in self.head}
        # an old server that says no length just hangs up when it has said all
        if code==56 and self.head and not names&{'content-length','transfer-encoding'}:code=0
        self.error=code or None
    def begin(self):
        """Until the answer begins."""
        OPEN[self.easy]=self;first=True
        while not self.told:self.step(not first);first=False
        self.status=self.code()
        if self.error and not self.status:self.fail()
    def fail(self):
        n=self.error
        if n==23:raise KeyboardInterrupt # only we can have broken it off: «cancel» fell between two of Python's steps
        said=(C.curl_easy_strerror(n) or b'').decode();e={60:CertificateVerifyError,35:SSLError,5:ProxyError,97:ProxyError}.get(n,TransportError)
        # the words by which the app knows that it is the network and not the site
        raise e({6:'could not resolve host',7:'connection refused',28:'timed out',56:'connection reset',52:'remote end closed connection'}.get(n,said)+f' (curl {n})')
    def readable(self):return True
    def read(self,size=-1):
        if size is None or size<0:size=None
        while not self.done and (size is None or len(self.data)<size):self.step(not self.data or size is None)
        if self.done and self.error and (size is None or len(self.data)<size):
            if self.error in (18,92,56):
                n=len(self.data);want=next((int(v) for k,v in self.head if k.lower()=='content-length' and v.isdigit()),None);self.close();raise IncompleteRead(partial=self.bytes_read+n,expected=want-self.bytes_read-n if want else None)
            try:self.fail()
            finally:self.close()
        size=len(self.data) if size is None else size;b=bytes(self.data[:size]);del self.data[:size];self.bytes_read+=len(b)
        if self.done and not self.data:self.close()
        return b
    def readinto(self,b):d=self.read(len(b));b[:len(d)]=d;return len(d)
    def close(self):
        if not self.closed and self.easy:
            OPEN.pop(self.easy,None);C.curl_multi_remove_handle(self.lines.multi,self.easy);C.curl_easy_cleanup(self.easy);self.easy=None
            if self.list:C.curl_slist_free_all(self.list);self.list=None
        super().close()
OPEN={}
class Answer(Response):
    def read(self,amt=None):
        d=self.fp.read(amt)
        if self.fp.closed:self.close()
        return d
class Told:
    def __init__(self,head):
        self.m=Message()
        for k,v in head:self.m.add_header(k,v)
    def info(self):return self.m
class BrowserRH(ImpersonateRequestHandler):
    RH_NAME='sahab';_SUPPORTED_URL_SCHEMES=('http','https');_SUPPORTED_PROXY_SCHEMES=('http','https','socks4','socks4a','socks5','socks5h');_SUPPORTED_FEATURES=(Features.NO_PROXY,Features.ALL_PROXY)
    _SUPPORTED_IMPERSONATE_TARGET_MAP=known()
    def _check_extensions(self,x):
        super()._check_extensions(x)
        for k in ('impersonate','cookiejar','timeout','legacy_ssl','keep_header_casing'):x.pop(k,None)
    def _send(self,r):
        target=self._get_request_target(r);browser=self._SUPPORTED_IMPERSONATE_TARGET_MAP.get(target) or next(iter(self._SUPPORTED_IMPERSONATE_TARGET_MAP.values()))
        head=dict(self._get_impersonate_headers(r));own=next((k for k in head if k.lower()=='cookie'),None);jar=self._get_cookiejar(r);url,method,data=r.url,r.method,r.data;timeout=self._calculate_timeout(r)
        if data is not None and not isinstance(data,bytes):data=data.read() if hasattr(data,'read') else b''.join(data)
        for turn in range(7):
            h=dict(head)
            if not own and (c:=jar.get_cookie_header(url)):h['Cookie']=c
            proxies=self._get_proxies(r);no=proxies.pop('no',None);w=Wire(url,method,h,data,browser,timeout,self.verify,select_proxy(url,proxies),no,self.source_address)
            try:w.begin()
            except BaseException:w.close();raise
            jar.extract_cookies(Told(w.head),urllib.request.Request(url))
            to=next((v for k,v in w.head if k.lower()=='location'),None);a=Answer(w,url,Many(w.head),w.status,w.reason,{'impersonate':target})
            if w.status not in (301,302,303,307,308) or not to:break
            if turn==6:raise HTTPError(a,redirect_loop=True)
            a.close();to=urljoin(url,to.encode('iso-8859-1').decode('utf-8','replace'));to=urllib.parse.quote(to,safe="%/:=&?~#+!$,;'@()*[]|")
            if own:head.pop(own,None);own=None
            if urlparse(to).hostname!=urlparse(url).hostname:head={k:v for k,v in head.items() if k.lower()!='authorization'}
            new=get_redirect_method(method,w.status)
            if new!=method:data=None;head={k:v for k,v in head.items() if k.lower() not in ('content-type','content-length')}
            url,method=to,new
        if not 200<=a.status<300:raise HTTPError(a)
        return a
class Many(list):
    def items(self):return iter(self)
if BrowserRH._SUPPORTED_IMPERSONATE_TARGET_MAP:register_rh(BrowserRH)
# only when a browser is asked for: everything else goes the way it always did
@register_preference(BrowserRH)
def last(rh,request):return -200
