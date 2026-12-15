package com.socialx.android.ui
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.socialx.android.data.*
import kotlinx.coroutines.launch

@Composable fun MomentsScreen(api:SocialXApi,user:UserDto){
 var moments by remember{mutableStateOf<List<MomentDto>>(emptyList())};var draft by remember{mutableStateOf("")}
 var loading by remember{mutableStateOf(true)};var publishing by remember{mutableStateOf(false)}
 var error by remember{mutableStateOf<String?>(null)};var notice by remember{mutableStateOf<String?>(null)}
 val scope= rememberCoroutineScope()
 fun refresh(){scope.launch{loading=true;error=null;try{val r=api.moments();if(r.isSuccessful)moments=r.body()?.moments.orEmpty()else error=r.errorText()}catch(_:Exception){error="Couldn't load Moments."};loading=false}}
 LaunchedEffect(Unit){refresh()}
 Column(Modifier.fillMaxSize().padding(horizontal=16.dp)){
  Row(Modifier.fillMaxWidth().padding(vertical=12.dp),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text("Moments",fontSize=26.sp,fontWeight=FontWeight.Bold);Text("Quick updates · disappear after 24 hours",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)};IconButton(onClick={refresh()}){Icon(Icons.Default.Refresh,"Refresh Moments")}}
  Card(shape=RoundedCornerShape(20.dp)){Column(Modifier.fillMaxWidth().padding(14.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){
   Text("Share a moment",fontWeight=FontWeight.SemiBold)
   OutlinedTextField(draft,{draft=it.take(800);notice=null},modifier=Modifier.fillMaxWidth(),placeholder={Text("A quick update from your day…")},maxLines=4)
   Row(verticalAlignment=Alignment.CenterVertically){Text("Text-only sharing in this version",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.weight(1f));Button(enabled=draft.isNotBlank()&&!publishing,onClick={scope.launch{publishing=true;error=null;notice=null;try{val r=api.createMoment(mapOf("content" to draft.trim()));if(r.isSuccessful){draft="";notice="Moment shared.";refresh()}else error=r.errorText()}catch(_:Exception){error="Couldn't publish your moment."};publishing=false}}){if(publishing)CircularProgressIndicator(Modifier.size(16.dp),strokeWidth=2.dp)else Text("Share")}}
  }}
  if(notice!=null)Text(notice!!,color=MaterialTheme.colorScheme.primary,modifier=Modifier.padding(top=8.dp))
  if(error!=null)Text(error!!,color=MaterialTheme.colorScheme.error,modifier=Modifier.padding(top=8.dp))
  when{
   loading&&moments.isEmpty()->Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){CircularProgressIndicator()}
   moments.isEmpty()->Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){Column(horizontalAlignment=Alignment.CenterHorizontally){Icon(Icons.Default.AutoAwesome,null,modifier=Modifier.size(44.dp),tint=MaterialTheme.colorScheme.primary);Text("No active Moments",fontWeight=FontWeight.SemiBold);Text("Follow people to see their quick updates.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}}
   else->LazyColumn(contentPadding=PaddingValues(vertical=12.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){items(moments,key={it.id}){moment->
    var reaction by remember(moment.id){mutableStateOf(moment.myReaction)}
    Card(shape=RoundedCornerShape(20.dp)){Column(Modifier.fillMaxWidth().padding(14.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){
     Row(verticalAlignment=Alignment.CenterVertically){
      if(!moment.avatarUrl.isNullOrBlank())AsyncImage(moment.avatarUrl,moment.authorName,Modifier.size(40.dp).clip(CircleShape))
      else Box(Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),contentAlignment=Alignment.Center){Text((moment.authorName?: "S").take(1),fontWeight=FontWeight.Bold)}
      Spacer(Modifier.width(10.dp));Column(Modifier.weight(1f)){Text(moment.authorName?: "SOCIALX member",fontWeight=FontWeight.SemiBold);Text("@"+(moment.handle?: "member"),style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
      Text(if(moment.viewed)"Viewed" else "New",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.primary)
     }
     if(!moment.content.isNullOrBlank())Text(moment.content,style=MaterialTheme.typography.bodyLarge)
     if(moment.mediaType=="image"&&!moment.mediaUrl.isNullOrBlank())AsyncImage(moment.mediaUrl,"Moment media",Modifier.fillMaxWidth().heightIn(max=320.dp).clip(RoundedCornerShape(14.dp)))
     Row(verticalAlignment=Alignment.CenterVertically){Text(moment.viewerCount.toString()+" views · "+moment.reactionCount+" reactions",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.weight(1f));listOf("❤️","🔥","👏","✨","😂").forEach{emoji->TextButton(onClick={scope.launch{try{val r=api.reactToMoment(moment.id,mapOf("reaction" to emoji));if(r.isSuccessful)reaction=emoji else error=r.errorText()}catch(_:Exception){error="Couldn't save reaction."}}},contentPadding=PaddingValues(horizontal=5.dp)){Text(if(reaction==emoji)emoji+" ✓" else emoji)}}}
    }}
    LaunchedEffect(moment.id){if(!moment.viewed&&moment.authorId!=user.id)runCatching{api.viewMoment(moment.id)}}
   }}
  }
 }
}
