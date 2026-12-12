package com.dsgame.pkgconverter

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.view.Gravity
import android.widget.*
import android.provider.OpenableColumns
import android.provider.DocumentsContract
import java.io.BufferedInputStream
import java.util.zip.ZipInputStream

class MainActivity : Activity() {
 private val pickFile=10; private val pickFolder=11
 private var source:Uri?=null
 private lateinit var result:TextView
 private lateinit var extract:Button
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState); window.statusBarColor=Color.rgb(8,12,22); render()}
 private fun render(){
  val root=LinearLayout(this).apply{orientation=1;setPadding(22,28,22,24);setBackgroundColor(Color.rgb(8,12,22))}
  val title=TextView(this).apply{text="DS GAME\nPKG CONVERTER";textSize=27f;gravity=Gravity.CENTER;setTextColor(Color.WHITE);setPadding(8,20,8,8)}
  val sub=TextView(this).apply{text="RMD • PS3 CFW / HEN • ANDROID";textSize=12f;gravity=Gravity.CENTER;setTextColor(Color.CYAN);setPadding(8,4,8,24)}
  val pick=Button(this).apply{text="PILIH FILE PKG";setOnClickListener{val i=Intent(Intent.ACTION_OPEN_DOCUMENT).apply{addCategory(Intent.CATEGORY_OPENABLE);type="*/*"};startActivityForResult(i,pickFile)}}
  result=TextView(this).apply{text="Belum ada file dipilih.";textSize=15f;setTextColor(Color.WHITE);setPadding(16,20,16,20);setBackgroundColor(Color.rgb(20,29,45))}
  extract=Button(this).apply{text="EKSTRAK ZIP KE FOLDER";isEnabled=false;setOnClickListener{val i=Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);startActivityForResult(i,pickFolder)}}
  val note=TextView(this).apply{text="\nCATATAN: PKG retail PS3 umumnya terenkripsi dan bukan ZIP. Aplikasi ini tidak membypass lisensi, dekripsi, atau proteksi game. Ekstraksi hanya tersedia untuk arsip ZIP valid yang boleh Anda proses.";textSize=12f;setTextColor(Color.LTGRAY)}
  root.addView(title);root.addView(sub);root.addView(pick);root.addView(result,LinearLayout.LayoutParams(-1,-2).apply{topMargin=16});root.addView(extract);root.addView(note);setContentView(root)
 }
 @Deprecated("SAF callback")
 override fun onActivityResult(req:Int,code:Int,data:Intent?){super.onActivityResult(req,code,data);if(code!=RESULT_OK||data?.data==null)return
  if(req==pickFile){source=data.data!!;contentResolver.takePersistableUriPermission(source!!,Intent.FLAG_GRANT_READ_URI_PERMISSION);inspect(source!!)}
  if(req==pickFolder){val tree=data.data!!;contentResolver.takePersistableUriPermission(tree,Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION);extractZip(source!!,tree)}
 }
 private fun inspect(uri:Uri){try{
  val name=contentResolver.query(uri,arrayOf(OpenableColumns.DISPLAY_NAME),null,null,null)?.use{if(it.moveToFirst())it.getString(0) else "file"}?:"file"
  val size=contentResolver.query(uri,arrayOf(OpenableColumns.SIZE),null,null,null)?.use{if(it.moveToFirst())it.getLong(0) else -1L}?:-1L
  val h=contentResolver.openInputStream(uri)!!.use{input->ByteArray(4).also{input.read(it)}}
  val ps3=h.contentEquals(byteArrayOf(0x7f,0x50,0x4b,0x47))
  val zip=h.size==4&&h[0]==0x50.toByte()&&h[1]==0x4b.toByte()&&(h[2]==3.toByte()||h[2]==5.toByte()||h[2]==7.toByte())
  extract.isEnabled=zip
  result.text="FILE: $name\nUKURAN: ${if(size>=0)"%.2f MB".format(size/1048576.0) else "?"}\nHEADER: ${h.joinToString(""){"%02X".format(it)}}\n\n"+when{ps3->"Header PS3 PKG terdeteksi. Tidak berarti paket dapat diubah menjadi folder game.";zip->"ZIP valid terdeteksi. Ekstraksi arsip tersedia.";else->"Format tidak dikenali sebagai PS3 PKG atau ZIP yang didukung."}
 }catch(e:Exception){result.text="Gagal membaca: ${e.message}";extract.isEnabled=false}}
 private fun extractZip(uri:Uri,tree:Uri){Thread{try{
  var entries=0;var bytes=0L
  val treeId=DocumentsContract.getTreeDocumentId(tree)
  val root=DocumentsContract.buildDocumentUriUsingTree(tree,treeId)
  contentResolver.openInputStream(uri)!!.use{raw->ZipInputStream(BufferedInputStream(raw)).use{z->
   var e=z.nextEntry
   while(e!=null){if(++entries>10000)error("Batas 10.000 entri")
    val path=e.name.replace('\\','/')
    if(path.startsWith("/")||path.split("/").any{it==".."})error("Path arsip tidak aman")
    val parts=path.split('/').filter{it.isNotBlank()}
    if(parts.isNotEmpty()){var parent=root
     for(p in parts.dropLast(if(e.isDirectory)0 else 1))parent=findOrCreate(parent,p,true)
     if(!e.isDirectory){val outDoc=findOrCreate(parent,parts.last(),false);contentResolver.openOutputStream(outDoc,"w")!!.use{out->val b=ByteArray(8192);while(true){val n=z.read(b);if(n<0)break;bytes+=n;if(bytes>2L*1024*1024*1024)error("Batas 2 GB");out.write(b,0,n)}}}
    };z.closeEntry();e=z.nextEntry
   }
  }}
  runOnUiThread{result.text+="\n\nSELESAI: $entries entri, ${"%.2f".format(bytes/1048576.0)} MB."}
 }catch(e:Exception){runOnUiThread{result.text+="\n\nGAGAL: ${e.message}"}}}.start()}
 private fun findOrCreate(parent:Uri,name:String,dir:Boolean):Uri{
  val child=DocumentsContract.buildChildDocumentsUriUsingTree(parent,DocumentsContract.getDocumentId(parent))
  contentResolver.query(child,arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID,DocumentsContract.Document.COLUMN_DISPLAY_NAME),null,null,null)?.use{c->while(c.moveToNext())if(c.getString(1)==name)return DocumentsContract.buildDocumentUriUsingTree(parent,c.getString(0))}
  return DocumentsContract.createDocument(contentResolver,parent,if(dir)DocumentsContract.Document.MIME_TYPE_DIR else "application/octet-stream",name)?:error("Gagal membuat $name")
 }
}
