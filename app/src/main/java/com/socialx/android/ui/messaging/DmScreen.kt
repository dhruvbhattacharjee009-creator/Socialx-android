package com.socialx.android.ui.messaging

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.paint
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.socialx.android.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@Composable
fun DmScreen(api:SocialXApi,currentUser:UserDto){
 var selected by remember{mutableStateOf<ConversationDto?>(null)}
 var newMessage by remember{mutableStateOf(false)}
 when {
  selected!=null->ChatScreen(api,currentUser,selected!!,{selected=null})
  newMessage->NewMessageScreen(api,{newMessage=false}){id->newMessage=false;selected=ConversationDto(id=id)}
  else->InboxScreen(api,currentUser,{newMessage=true},{selected=it})
 }
}

@Composable
private fun InboxScreen(api:SocialXApi,user:UserDto,onNew:()->Unit,onOpen:(ConversationDto)->Unit){
 var conversations by remember{mutableStateOf<List<ConversationDto>>(emptyList())}
 var query by remember{mutableStateOf("")}
 var inboxFilter by remember{mutableStateOf("all")}
 val visibleConversations = conversations.filter { c ->
  val peer = c.participants.firstOrNull()
  val name = peer?.nickname?.takeIf { it.isNotBlank() } ?: peer?.name ?: c.title.orEmpty()
  val filterMatches = inboxFilter == "all" || (inboxFilter == "groups" && c.type == "group") || (inboxFilter == "direct" && c.type != "group")
  filterMatches && (name.contains(query, true) || (peer?.username?.contains(query.removePrefix("@"), true) == true) || c.lastMessage.orEmpty().contains(query, true))
 }
 var loading by remember{mutableStateOf(true)}
 var error by remember{mutableStateOf<String?>(null)}
 var receipts by remember{mutableStateOf(true)}
 var settingsOpen by remember{mutableStateOf(false)}
 val context=LocalContext.current
 val localStore=remember(context){LocalChatStore(context)}
 val scope= rememberCoroutineScope()
 suspend fun refresh(){
  try{val r=api.conversations();if(r.isSuccessful){val fresh=r.body()?.conversations.orEmpty();conversations=fresh;withContext(Dispatchers.IO){localStore.saveConversations(user.id,fresh)};error=null}else error=r.errorText()}
  catch(_:Exception){error="Couldn't connect to your inbox."}
  loading=false
 }
 LaunchedEffect(Unit){
  conversations=withContext(Dispatchers.IO){localStore.conversations(user.id)}
  loading=conversations.isEmpty()
  runCatching{api.settings()}.getOrNull()?.let{if(it.isSuccessful)receipts=it.body()?.readReceiptsEnabled?:true}
  while(isActive){refresh();delay(15000)}
 }
 Column(Modifier.fillMaxSize()){
  Row(Modifier.fillMaxWidth().padding(horizontal=18.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically){
   Column(Modifier.weight(1f)){Text("Messages",fontSize=27.sp,fontWeight=FontWeight.Bold);Text("Your conversations",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
   IconButton(onClick={settingsOpen=true}){Icon(Icons.Default.Tune,"Message settings")}
   FilledIconButton(onClick=onNew){Icon(Icons.Default.Edit,"New message")}
  }
  OutlinedTextField(query,{query=it},modifier=Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=6.dp),singleLine=true,shape=RoundedCornerShape(18.dp),placeholder={Text("Search conversations")},leadingIcon={Icon(Icons.Default.Search,null)},trailingIcon={if(query.isNotEmpty())IconButton(onClick={query=""}){Icon(Icons.Default.Close,"Clear search")}})
  Row(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=5.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
   FilterChip(selected=inboxFilter=="all",onClick={inboxFilter="all"},label={Text("All")})
   FilterChip(selected=inboxFilter=="direct",onClick={inboxFilter="direct"},label={Text("Direct")})
   FilterChip(selected=inboxFilter=="groups",onClick={inboxFilter="groups"},label={Text("Groups")})
   Spacer(Modifier.weight(1f));IconButton(onClick={scope.launch{loading=true;refresh()}},modifier=Modifier.size(40.dp)){Icon(Icons.Default.Refresh,"Refresh inbox")}
  }
  when{
   loading&&conversations.isEmpty()->Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){CircularProgressIndicator()}
   error!=null&&conversations.isEmpty()->Column(Modifier.fillMaxSize().padding(24.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){Icon(Icons.Default.CloudOff,null,tint=MaterialTheme.colorScheme.error,modifier=Modifier.size(40.dp));Text(error!!,color=MaterialTheme.colorScheme.error);TextButton(onClick={scope.launch{loading=true;refresh()}}){Text("Try again")}}
   conversations.isEmpty()->Column(Modifier.fillMaxSize().padding(28.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){Icon(Icons.Default.ChatBubbleOutline,null,tint=MaterialTheme.colorScheme.primary,modifier=Modifier.size(54.dp));Spacer(Modifier.height(12.dp));Text("Start a conversation",fontSize=21.sp,fontWeight=FontWeight.Bold);Text("Find someone on SOCIALX and say hello.",color=MaterialTheme.colorScheme.onSurfaceVariant);Spacer(Modifier.height(14.dp));Button(onClick=onNew){Text("New message")}}
   visibleConversations.isEmpty()->Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){Text(if(query.isBlank())"Start a conversation" else "No conversations match that search.",color=MaterialTheme.colorScheme.onSurfaceVariant)}
   else->LazyColumn(contentPadding=PaddingValues(bottom=20.dp)){
    items(visibleConversations,key={it.id}){c->
     val peer=c.participants.firstOrNull()
     val title=peer?.nickname?.takeIf{it.isNotBlank()}?:peer?.name?:c.title?:"Conversation"
     Row(Modifier.fillMaxWidth().clickable{onOpen(c)}.padding(horizontal=16.dp,vertical=12.dp),verticalAlignment=Alignment.CenterVertically){
      if(c.type=="group")Box(Modifier.size(54.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),contentAlignment=Alignment.Center){Icon(Icons.Default.Groups,null,tint=MaterialTheme.colorScheme.onPrimaryContainer,modifier=Modifier.size(28.dp))}else Avatar(peer?.avatarUrl,title,54)
      Spacer(Modifier.width(13.dp))
      Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){Text(title,fontWeight=FontWeight.SemiBold,fontSize=16.sp);Text(c.lastMessage?.ifBlank{"Start a conversation"}?:"Start a conversation",maxLines=1,style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant);if(c.type=="group")Text("${c.participants.size+1} members · Group",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.outline)}
      Text(timeLabel(c.lastMessageAt?:c.updatedAt),style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant);Icon(Icons.Default.ChevronRight,null,tint=MaterialTheme.colorScheme.outline)
     }
     HorizontalDivider(Modifier.padding(start=82.dp),color=MaterialTheme.colorScheme.outlineVariant.copy(alpha=.55f))
    }
   }
  }
 }
 if(settingsOpen)AlertDialog(onDismissRequest={settingsOpen=false},title={Text("Message settings")},text={
  Column{
   Row(verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text("Seen receipts",fontWeight=FontWeight.SemiBold);Text("Let people know when you've read their messages.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
    Switch(checked=receipts,onCheckedChange={enabled->scope.launch{val r=runCatching{api.updateSettings(mapOf("readReceiptsEnabled" to enabled))}.getOrNull();if(r?.isSuccessful==true)receipts=r.body()?.readReceiptsEnabled?:enabled}}
   )}
   Spacer(Modifier.height(8.dp));Text("Messages automatically expire after 72 hours.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
  }
 },confirmButton={TextButton(onClick={settingsOpen=false}){Text("Done")}})
}

@Composable
private fun NewMessageScreen(api:SocialXApi,onBack:()->Unit,onOpened:(String)->Unit){
 var query by remember{mutableStateOf("")}
 var members by remember{mutableStateOf<List<MemberDto>>(emptyList())}
 var loading by remember{mutableStateOf(false)}
 var error by remember{mutableStateOf<String?>(null)}
 var groupMode by remember{mutableStateOf(false)}
 var groupTitle by remember{mutableStateOf("")}
 var selectedMembers by remember{mutableStateOf<Set<String>>(emptySet())}
 val scope= rememberCoroutineScope()
 fun search(q:String){scope.launch{loading=true;error=null;try{val r=api.discover(q);if(r.isSuccessful)members=r.body()?.members.orEmpty() else error=r.errorText()}catch(_:Exception){error="Search is unavailable right now."};loading=false}}
 fun startDirect(member:MemberDto){scope.launch{loading=true;error=null;try{val r=api.createConversation(mapOf("type" to "direct","memberIds" to listOf(member.id)));if(r.isSuccessful)r.body()?.conversationId?.let(onOpened)else error=r.errorText()}catch(_:Exception){error="Couldn't start this conversation."};loading=false}}
 fun createGroup(){if(groupTitle.isBlank()||selectedMembers.isEmpty())return;scope.launch{loading=true;error=null;try{val r=api.createConversation(mapOf("type" to "group","title" to groupTitle.trim(),"memberIds" to selectedMembers.toList()));if(r.isSuccessful)r.body()?.conversationId?.let(onOpened)else error=r.errorText()}catch(_:Exception){error="Couldn't create this group."};loading=false}}
 LaunchedEffect(Unit){search("")}
 Column(Modifier.fillMaxSize()){
  Row(Modifier.fillMaxWidth().padding(horizontal=8.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically){
   IconButton(onClick=onBack){Icon(Icons.Default.ArrowBack,"Back")}
   Text(if(groupMode)"New group" else "New message",fontSize=22.sp,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f))
   TextButton(onClick={groupMode=!groupMode;selectedMembers=emptySet();error=null}){Text(if(groupMode)"Direct" else "Group")}
  }
  if(groupMode)OutlinedTextField(groupTitle,{groupTitle=it.take(60)},placeholder={Text("Group name")},singleLine=true,shape=RoundedCornerShape(16.dp),modifier=Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=4.dp))
  OutlinedTextField(query,{query=it},placeholder={Text("Search people by name or username")},leadingIcon={Icon(Icons.Default.Search,null)},singleLine=true,shape=RoundedCornerShape(18.dp),modifier=Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=6.dp))
  Button(onClick={search(query.trim())},enabled=!loading,modifier=Modifier.padding(horizontal=16.dp,vertical=6.dp)){Text("Search people")}
  if(groupMode)Text("${selectedMembers.size} selected · Choose people to add",style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.padding(horizontal=18.dp,vertical=4.dp))
  if(loading)LinearProgressIndicator(Modifier.fillMaxWidth())
  if(error!=null)Text(error!!,color=MaterialTheme.colorScheme.error,modifier=Modifier.padding(16.dp))
  LazyColumn(Modifier.weight(1f)){items(members,key={it.id}){m->
   val selected=m.id in selectedMembers
   Row(Modifier.fillMaxWidth().clickable(enabled=!loading){if(groupMode)selectedMembers=if(selected)selectedMembers-m.id else selectedMembers+m.id else startDirect(m)}.padding(horizontal=16.dp,vertical=11.dp),verticalAlignment=Alignment.CenterVertically){
    Avatar(m.avatarUrl,m.name,46);Spacer(Modifier.width(12.dp));Column(Modifier.weight(1f)){Text(m.name,fontWeight=FontWeight.SemiBold);Text("@${m.username?:"member"}",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
    if(groupMode)Checkbox(checked=selected,onCheckedChange={checked->selectedMembers=if(checked)selectedMembers+m.id else selectedMembers-m.id},enabled=!loading)
    else Icon(Icons.Default.Send,null,tint=MaterialTheme.colorScheme.primary)
   };HorizontalDivider(Modifier.padding(start=74.dp))
  }}
  if(groupMode)Button(onClick={createGroup()},enabled=!loading&&groupTitle.isNotBlank()&&selectedMembers.isNotEmpty(),modifier=Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=10.dp).height(50.dp)){Text(if(loading)"Creating…" else "Create group chat")}
 }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun ChatScreen(api:SocialXApi,user:UserDto,initial:ConversationDto,onBack:()->Unit){
 var conversation by remember{mutableStateOf(initial)}
 var messages by remember{mutableStateOf<List<MessageDto>>(emptyList())}\n var showingLocalCache by remember{mutableStateOf(false)}
 var draft by remember{mutableStateOf("")};var loading by remember{mutableStateOf(true)}
 var sending by remember{mutableStateOf(false)};var error by remember{mutableStateOf<String?>(null)}
 var nickname by remember{mutableStateOf<String?>(null)};var nicknameDialog by remember{mutableStateOf(false)};var nicknameInput by remember{mutableStateOf("")}
 var selectedMessage by remember{mutableStateOf<MessageDto?>(null)}
 var themePicker by remember{mutableStateOf(false)}
 var messageSearchOpen by remember{mutableStateOf(false)}
 var messageQuery by remember{mutableStateOf("")}
 val context= LocalContext.current
 val localStore=remember(context){LocalChatStore(context)}
 val themes=listOf("Classic" to 0xFF6750A4L,"Ocean" to 0xFF176B87L,"Sunset" to 0xFFB65345L,"Forest" to 0xFF347653L,"Rose" to 0xFFB64F78L,"Midnight" to 0xFF394867L,"DOOMSDAY" to 0xFFC49A52L)
 var themeColor by remember(conversation.id){mutableLongStateOf(context.getSharedPreferences("socialx_chat_themes",0).getLong(conversation.id,0xFF6750A4L))}
 val accent=Color(themeColor)
 val doomsday=themeColor==0xFFC49A52L
 val chatBackground=if(doomsday)Color(0x99130F0A) else MaterialTheme.colorScheme.background
 val goldText=Color(0xFFE8C98A)
 val emeraldBubble=Color(0xFF183B2B)
 val scope= rememberCoroutineScope();val listState= rememberLazyListState()
 val filteredMessages=messages.filter{messageQuery.isBlank()||it.content.contains(messageQuery,true)}
 val peer=conversation.participants.firstOrNull()
 val title=if(conversation.type=="group")conversation.title?: "Group chat" else nickname?.takeIf{it.isNotBlank()}?:peer?.nickname?.takeIf{it.isNotBlank()}?:peer?.name?: "Conversation"
 suspend fun load(){
  try{val r=api.messages(conversation.id);if(r.isSuccessful){messages=r.body()?.messages.orEmpty();withContext(Dispatchers.IO){localStore.saveMessages(user.id,conversation.id,messages)};showingLocalCache=false;error=null}else error=r.errorText()}
  catch(_:Exception){error="Connection lost. Trying to reconnect…"}
  loading=false
 }
 LaunchedEffect(conversation.id){
  val cached=withContext(Dispatchers.IO){localStore.messages(user.id,conversation.id)}
  if(cached.isNotEmpty()){messages=cached;showingLocalCache=true;loading=false}
  if(conversation.participants.isEmpty()){
   runCatching { api.conversations() }.getOrNull()?.let { response ->
    if(response.isSuccessful) conversation = response.body()?.conversations?.firstOrNull { it.id == conversation.id } ?: conversation
   }
  }
  if(conversation.type!="group")runCatching{api.nickname(conversation.id)}.getOrNull()?.let{if(it.isSuccessful)nickname=it.body()?.nickname}
  while(isActive){load();delay(8000)}
 }
 LaunchedEffect(messages.size){if(messages.isNotEmpty())listState.animateScrollToItem(messages.lastIndex)}
 suspend fun send(){
  if(draft.isBlank()||sending)return
  sending=true
  try{val r=api.sendMessage(conversation.id,mapOf("content" to draft.trim()));if(r.isSuccessful){draft="";load()}else error=r.errorText()}
  catch(_:Exception){error="Message not sent. Check your connection."}
  sending=false
 }
 Column(Modifier.fillMaxSize().then(if(doomsday)Modifier.paint(painterResource(com.socialx.android.R.drawable.doomsday_wallpaper),contentScale=ContentScale.Crop) else Modifier).background(chatBackground)){
  Row(Modifier.fillMaxWidth().background(if(doomsday)Color(0xBB21170D) else chatBackground).padding(horizontal=6.dp,vertical=5.dp),verticalAlignment=Alignment.CenterVertically){
   IconButton(onClick=onBack){Icon(Icons.Default.ArrowBack,"Back")}
   if(conversation.type=="group")Box(Modifier.size(42.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),contentAlignment=Alignment.Center){Icon(Icons.Default.Groups,null,tint=MaterialTheme.colorScheme.onPrimaryContainer)}else Avatar(peer?.avatarUrl,title,42)
   Spacer(Modifier.width(10.dp))
   Column(Modifier.weight(1f)){Text(title,fontWeight=FontWeight.SemiBold,fontSize=16.sp,maxLines=1,color=if(doomsday)goldText else MaterialTheme.colorScheme.onSurface);Text(if(conversation.type=="group")"${conversation.participants.size+1} members · Group chat" else peer?.username?.let{"@$it"}?:"SOCIALX conversation",style=MaterialTheme.typography.labelSmall,color=if(doomsday)Color(0xFFB4A38A) else MaterialTheme.colorScheme.onSurfaceVariant)}
   IconButton(onClick={messageSearchOpen=!messageSearchOpen;messageQuery=""}){Icon(Icons.Default.Search,"Search messages")}
   IconButton(onClick={themePicker=true}){Icon(Icons.Default.Palette,"Chat theme")}
   if(conversation.type!="group")IconButton(onClick={nicknameInput=nickname.orEmpty();nicknameDialog=true}){Icon(Icons.Default.Edit,"Set nickname")}
  }
  if(messageSearchOpen)OutlinedTextField(messageQuery,{messageQuery=it},modifier=Modifier.fillMaxWidth().padding(horizontal=14.dp,vertical=6.dp),singleLine=true,placeholder={Text("Search in this conversation")},leadingIcon={Icon(Icons.Default.Search,null)},trailingIcon={IconButton(onClick={messageQuery="";messageSearchOpen=false}){Icon(Icons.Default.Close,"Close search")}})
  HorizontalDivider()
  Row(Modifier.fillMaxWidth().background(if(doomsday)Color(0xAA2A2115) else MaterialTheme.colorScheme.secondaryContainer.copy(alpha=.55f)).padding(horizontal=14.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically){Icon(Icons.Default.Timer,null,modifier=Modifier.size(16.dp),tint=if(doomsday)goldText else MaterialTheme.colorScheme.onSecondaryContainer);Spacer(Modifier.width(7.dp));Text("Messages disappear after 72 hours",style=MaterialTheme.typography.labelSmall,color=if(doomsday)goldText else MaterialTheme.colorScheme.onSecondaryContainer)}
  when{
   loading&&messages.isEmpty()->Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center){CircularProgressIndicator()}
   error!=null&&messages.isEmpty()->Column(Modifier.weight(1f).fillMaxWidth().padding(24.dp),verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally){Icon(Icons.Default.CloudOff,null,tint=MaterialTheme.colorScheme.error,modifier=Modifier.size(40.dp));Text(error!!,color=MaterialTheme.colorScheme.error);TextButton(onClick={scope.launch{loading=true;load()}}){Text("Try again")}}
   messages.isEmpty()->Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center){Column(horizontalAlignment=Alignment.CenterHorizontally){Avatar(peer?.avatarUrl,title,68);Spacer(Modifier.height(12.dp));Text("You're connected",fontWeight=FontWeight.Bold,fontSize=20.sp);Text("Send a message to start chatting.",color=MaterialTheme.colorScheme.onSurfaceVariant)}}
   filteredMessages.isEmpty()->Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center){Text(if(messageQuery.isBlank())"No messages yet" else "No messages found.",color=MaterialTheme.colorScheme.onSurfaceVariant)}
   else->LazyColumn(Modifier.weight(1f).fillMaxWidth().background(if(doomsday)Color(0x8817130D) else accent.copy(alpha=.035f)),state=listState,contentPadding=PaddingValues(horizontal=14.dp,vertical=14.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){
    items(filteredMessages,key={it.id}){m->
     val mine=m.senderId==user.id
     Column(Modifier.fillMaxWidth(),horizontalAlignment=if(mine)Alignment.End else Alignment.Start){
      if(!mine && conversation.type=="group")Text(m.senderName?: "Group member",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.padding(start=36.dp,bottom=3.dp))
      Row(verticalAlignment=Alignment.Bottom,horizontalArrangement=if(mine)Arrangement.End else Arrangement.Start){
       if(!mine){Avatar(m.senderAvatarUrl,m.senderName?:title,28);Spacer(Modifier.width(7.dp))}
       Surface(color=if(mine)accent.copy(alpha=if(doomsday).30f else .20f) else if(doomsday)emeraldBubble else MaterialTheme.colorScheme.surfaceVariant,shape=RoundedCornerShape(topStart=18.dp,topEnd=18.dp,bottomStart=if(mine)18.dp else 5.dp,bottomEnd=if(mine)5.dp else 18.dp),modifier=Modifier.widthIn(max=300.dp).combinedClickable(onClick={},onLongClick={if(mine)selectedMessage=m})){
        Text(m.content,Modifier.padding(horizontal=14.dp,vertical=10.dp),color=if(doomsday)if(mine)Color(0xFF1C160C) else Color(0xFFE5D8BD) else MaterialTheme.colorScheme.onSurface)
       }
      }
      Row(verticalAlignment=Alignment.CenterVertically){Text(timeLabel(m.createdAt),style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.outline);if(mine){Spacer(Modifier.width(5.dp));Text(if(m.seen)"Seen" else "Sent",style=MaterialTheme.typography.labelSmall,color=if(m.seen)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)}}
     }
    }
   }
  }
  if(showingLocalCache)Text("Showing saved messages · syncing when connected",style=MaterialTheme.typography.labelSmall,color=if(doomsday)goldText else MaterialTheme.colorScheme.primary,modifier=Modifier.padding(horizontal=14.dp,vertical=3.dp))\n  if(error!=null&&messages.isNotEmpty())Text(error!!,style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.error,modifier=Modifier.padding(horizontal=14.dp))
  Row(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(horizontal=10.dp,vertical=8.dp),verticalAlignment=Alignment.Bottom){
   OutlinedTextField(draft,{if(it.length<=4000)draft=it},placeholder={Text("Message…")},maxLines=5,shape=RoundedCornerShape(24.dp),modifier=Modifier.weight(1f),keyboardOptions=KeyboardOptions(imeAction=ImeAction.Send),keyboardActions=KeyboardActions(onSend={scope.launch{send()}}))
   Spacer(Modifier.width(8.dp))
   FilledIconButton(enabled=draft.isNotBlank()&&!sending,onClick={scope.launch{send()}},modifier=Modifier.padding(bottom=4.dp).size(48.dp)){if(sending)CircularProgressIndicator(Modifier.size(18.dp),strokeWidth=2.dp)else Icon(Icons.Default.Send,"Send message")}
  }
 }
 if(themePicker)AlertDialog(onDismissRequest={themePicker=false},title={Text("Chat theme")},text={
  Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
   Text("Choose a look for this conversation. Themes are saved on this device.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
   Surface(color=Color(0xFF1B160E),shape=RoundedCornerShape(16.dp),modifier=Modifier.fillMaxWidth()){
    Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
     Row(verticalAlignment=Alignment.CenterVertically){Text("DOOMSDAY",color=Color(0xFFE5C27A),fontWeight=FontWeight.Black,letterSpacing=2.sp);Spacer(Modifier.weight(1f));Surface(color=Color(0xFF31523B),shape=RoundedCornerShape(50)){Text("LIMITED DROP",modifier=Modifier.padding(horizontal=8.dp,vertical=4.dp),color=Color.White,fontSize=9.sp,fontWeight=FontWeight.Bold)}}
     Text("THE LAST LIGHT.",color=Color(0xFFF2E5C8),fontWeight=FontWeight.Bold)
     Text("A SOCIALX limited-edition edition inspired by ancient prophecy, golden light and the emerald guardian.",color=Color(0xFFC6B99F),style=MaterialTheme.typography.bodySmall)
    }
   }
   themes.forEach{(name,value)->
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable{themeColor=value;context.getSharedPreferences("socialx_chat_themes",0).edit().putLong(conversation.id,value).apply();themePicker=false}.padding(10.dp),verticalAlignment=Alignment.CenterVertically){
     Box(Modifier.size(28.dp).clip(CircleShape).background(Color(value)))
     Spacer(Modifier.width(12.dp));Column(Modifier.weight(1f)){Text(name,fontWeight=FontWeight.Medium);if(name=="DOOMSDAY")Text("Exclusive SOCIALX edition",fontSize=10.sp,color=Color(0xFFC49A52))}
     if(themeColor==value)Icon(Icons.Default.Check,"Selected",tint=Color(value))
    }
   }
  }
 },confirmButton={TextButton(onClick={themePicker=false}){Text("Done")}})
 if(selectedMessage!=null)AlertDialog(onDismissRequest={selectedMessage=null},title={Text("Unsend message?")},text={Text("This message will be removed from the conversation.")},confirmButton={TextButton(onClick={scope.launch{val target=selectedMessage;if(target!=null){try{val r=api.unsendMessage(conversation.id,target.id);if(r.isSuccessful)messages=messages.filterNot{it.id==target.id}else error=r.errorText()}catch(_:Exception){error="Couldn't unsend this message."}};selectedMessage=null}}){Text("Unsend",color=MaterialTheme.colorScheme.error)}},dismissButton={TextButton(onClick={selectedMessage=null}){Text("Cancel")}})
 if(nicknameDialog)AlertDialog(onDismissRequest={nicknameDialog=false},title={Text("Nickname")},text={OutlinedTextField(nicknameInput,{nicknameInput=it.take(40)},label={Text("Name shown in this chat")},singleLine=true)},confirmButton={TextButton(onClick={scope.launch{try{val r=api.setNickname(conversation.id,mapOf("nickname" to nicknameInput.trim()));if(r.isSuccessful){nickname=r.body()?.nickname;nicknameDialog=false}else error=r.errorText()}catch(_:Exception){error="Couldn't save nickname."}}}){Text("Save")}},dismissButton={TextButton(onClick={nicknameDialog=false}){Text("Cancel")}})
}

@Composable
private fun Avatar(url:String?,name:String,size:Int){
 if(!url.isNullOrBlank())AsyncImage(model=url,contentDescription="$name profile photo",modifier=Modifier.size(size.dp).clip(CircleShape))
 else Box(Modifier.size(size.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),contentAlignment=Alignment.Center){Text(name.take(1).uppercase(),fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.onPrimaryContainer)}
}
private fun timeLabel(value:String?):String=try{value?.substringAfter("T")?.take(5).orEmpty()}catch(_:Exception){""}
