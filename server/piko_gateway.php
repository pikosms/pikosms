<?php
declare(strict_types=1);
header('Content-Type: application/json; charset=utf-8');
function reply(int $code,array $data): never {http_response_code($code);echo json_encode($data,JSON_UNESCAPED_UNICODE);exit;}
if ($_SERVER['REQUEST_METHOD'] !== 'POST') reply(405,['error'=>'POST required']);
// Place configuration outside public_html; adjust path if necessary.
$config = require dirname(__DIR__).'/piko_gateway_config.php';
$action=$_GET['action']??'submit';
$key=$_SERVER['HTTP_AUTHORIZATION']??$_SERVER['REDIRECT_HTTP_AUTHORIZATION']??'';
$expected=$action==='submit'?$config['panel_token']:$config['device_token'];
if(strlen($expected)<32 || !hash_equals($expected,$key)) reply(401,['error'=>'Unauthorized']);
$raw=file_get_contents('php://input',false,null,0,16384); $body=json_decode($raw,true); if(!is_array($body))reply(400,['error'=>'Invalid JSON']);
try {
$db=new PDO('sqlite:'.$config['database'],null,null,[PDO::ATTR_ERRMODE=>PDO::ERRMODE_EXCEPTION]);
$db->exec('PRAGMA busy_timeout=5000');
$db->exec("CREATE TABLE IF NOT EXISTS jobs(id TEXT PRIMARY KEY, phone TEXT NOT NULL, message TEXT NOT NULL, status TEXT NOT NULL, created INTEGER NOT NULL)");
if($action==='submit'){
$p=preg_replace('/\D/','',(string)($body['to']??'')); if(preg_match('/^5\d{9}$/',$p))$p='90'.$p; if(preg_match('/^05\d{9}$/',$p))$p='9'.$p;
$m=trim((string)($body['message']??'')); if(!preg_match('/^905\d{9}$/',$p)||$m===''||strlen($m)>4000)reply(400,['error'=>'Invalid phone/message']);
if(!in_array($p,$config['allowed_numbers'],true))reply(403,['error'=>'Recipient not approved']);
$id=bin2hex(random_bytes(16));$s=$db->prepare("INSERT INTO jobs VALUES(?,?,?,'pending',?)");$s->execute([$id,$p,$m,time()]);reply(202,['id'=>$id,'status'=>'queued_not_sent']);
}
if($action==='claim'){
$db->exec('BEGIN IMMEDIATE');$r=$db->query("SELECT id,phone AS 'to',message FROM jobs WHERE status='pending' ORDER BY created,id LIMIT 1")->fetch(PDO::FETCH_ASSOC);if($r){$s=$db->prepare("UPDATE jobs SET status='claimed' WHERE id=?");$s->execute([$r['id']]);}$db->exec('COMMIT');reply(200,['job'=>$r?:null]);
}
if($action==='close'){$s=$db->prepare("UPDATE jobs SET status='closed_unverified' WHERE id=? AND status='claimed'");$s->execute([(string)($body['id']??'')]);reply($s->rowCount()?200:409,['status'=>'closed_unverified']);}
reply(404,['error'=>'Unknown action']);
}catch(Throwable $e){error_log('Piko gateway: '.$e->getMessage());reply(500,['error'=>'Server error']);}
