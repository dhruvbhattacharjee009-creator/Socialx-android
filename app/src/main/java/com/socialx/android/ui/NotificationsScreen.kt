package com.socialx.android.ui
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.socialx.android.data.*
import kotlinx.coroutines.launch

@Composable fun NotificationsScreen(api:SocialXApi){
 var rows by remember{mutableStateOf<List<NotificationDto>>(emptyList())};var unread by remember{mutableIntStateOf(0)}
 var loading by remember{mutableStateOf(true)};var error by remember{mutableStateOf<String?>(null)}
 val scope= rememberCoroutineScope()
 fun refresh(){scope.launch{loading=true;error=null;try{val r=api.notifications();if(r.isSuccessful){rows=r.body()?.notifications.orEmpty();unread=r.body()?.unread?:0}else error=r.errorText()}catch(_:Exception){error="Couldn't load notifications."};loading=false}}
 LaunchedEffect(Unit){refresh()}
 Column(Modifier.fillMaxSize().padding(horizontal=16.dp)){
  Row(Modifier.fillMaxWidth().padding(vertical=12.dp),verticalAlignment=Alignment.CenterVertically){
   Column(Modifier.weight(1f)){Text("Notifications",fontSize=26.sp,fontWeight=FontWeight.Bold);Text(if(unread==0)"You're all caught up" else unread.toString()+" unread",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
   TextButton(enabled=unread>0,onClick={scope.launch{try{val r=api.markNotificationsRead();if(r.isSuccessful){unread=0;rows=rows.map{it.copy(readAt=it.readAt?: "read")}}else error=r.errorText()}catch(_:Exception){error="Couldn't update notifications."}}}){Text("Mark all read")}
   IconButton(onClick={refresh()}){Icon(Icons.Default.Refresh,"Refresh")}
  }
  when{
   loading&&rows.isEmpty()->Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){CircularProgressIndicator()}
   error!=null&&rows.isEmpty()->Column(Modifier.fillMaxSize(),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){Icon(Icons.Default.CloudOff,null);Text(error!!,color=MaterialTheme.colorScheme.error);TextButton(onClick={refresh()}){Text("Try again")}}
   rows.isEmpty()->Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){Column(horizontalAlignment=Alignment.CenterHorizontally){Icon(Icons.Default.NotificationsNone,null,modifier=Modifier.size(48.dp),tint=MaterialTheme.colorScheme.primary);Text("No notifications yet",fontWeight=FontWeight.SemiBold);Text("Your SOCIALX updates will appear here.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}}
   else->LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp),contentPadding=PaddingValues(bottom=20.dp)){items(rows,key={it.id}){item->
    Card(colors=CardDefaults.cardColors(containerColor=if(item.readAt==null)MaterialTheme.colorScheme.primaryContainer.copy(alpha=.45f) else MaterialTheme.colorScheme.surface)){
     Row(Modifier.fillMaxWidth().padding(14.dp),verticalAlignment=Alignment.CenterVertically){
      Icon(Icons.Default.NotificationsActive,null,tint=MaterialTheme.colorScheme.primary,modifier=Modifier.size(28.dp));Spacer(Modifier.width(12.dp))
      Column(Modifier.weight(1f)){Text(notificationLabel(item),fontWeight=if(item.readAt==null)FontWeight.SemiBold else FontWeight.Normal);Text("@"+(item.actorUsername?: "member")+" · "+(item.createdAt?.substringBefore("T")?: "Recently"),style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
      if(item.readAt==null)Surface(Modifier.size(8.dp),shape=MaterialTheme.shapes.small,color=MaterialTheme.colorScheme.primary){}
     }
    }
   }}
  }
 }
}
private fun notificationLabel(n:NotificationDto):String{
 val name=n.actorName?: "Someone"
 return when(n.type?.lowercase()){"follow","new_follower"->name+" started following you.";"like","post_like"->name+" liked your post.";"comment","post_comment"->name+" commented on your post.";"repost"->name+" reposted your post.";"message","dm"->name+" sent you a message.";else->name+" interacted with you on SOCIALX."}
}
