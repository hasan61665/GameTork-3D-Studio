import hashlib,hmac,datetime,sys
body='{"JobId":"0"}'
t=1700000000
day=datetime.datetime.fromtimestamp(t,datetime.timezone.utc).strftime('%Y-%m-%d')
sha=lambda s:hashlib.sha256(s.encode()).hexdigest()
hm=lambda k,s:hmac.new(k,s.encode(),hashlib.sha256).digest()
scope=day+'/hunyuan/tc3_request'
canonical='POST\n/\n\ncontent-type:application/json; charset=utf-8\nhost:hunyuan.intl.tencentcloudapi.com\n\ncontent-type;host\n'+sha(body)
sign='TC3-HMAC-SHA256\n'+str(t)+'\n'+scope+'\n'+sha(canonical)
k=hm(hm(hm(b'TC3test-key',day),'hunyuan'),'tc3_request')
expected='TC3-HMAC-SHA256 Credential=TESTID/'+scope+', SignedHeaders=content-type;host, Signature='+hm(k,sign).hex()
assert open(sys.argv[1]).read().strip()==expected
print('TC3 signature matches independent Python implementation')
