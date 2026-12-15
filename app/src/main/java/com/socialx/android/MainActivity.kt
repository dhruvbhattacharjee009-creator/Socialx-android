package com.socialx.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.socialx.android.data.*
import com.socialx.android.ui.theme.SocialXTheme
import com.socialx.android.ui.messaging.DmScreen
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class Destination(val label:String){Home("Home"),Explore("Explore"),Moments("Moments"),Create("Create"),Messages("Messages"),Profile("Profile"),Notifications("Alerts"),Saved("Saved")}
class MainActivity:ComponentActivity(){
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);window.attributes=window.attributes.apply{preferredRefreshRate=60f};val api=ApiClient.api(applicationContext);val prefs=getSharedPreferences("socialx_ui",MODE_PRIVATE);setContent{var dark by remember{mutableStateOf(prefs.getBoolean("dark_theme",true))};SocialXTheme(darkTheme=dark,content={SocialXRoot(api,{dark=!dark;prefs.edit().putBoolean("dark_theme",dark).apply()})})}}
}

@Composable private fun SocialXRoot(api:SocialXApi,onThemeToggle:()->Unit){
 var user by remember{mutableStateOf<UserDto?>(null)}
 val signedInUser = user
 var loading by remember{mutableStateOf(true)}
 var connectionError by remember{mutableStateOf<String?>(null)}
 LaunchedEffect(Unit){try{val r=api.me();if(r.isSuccessful)user=r.body()?.user else if(r.code()!=401)connectionError=r.errorText()}catch(_:Exception){connectionError="Can't connect to SOCIALX. Check your internet connection."};loading=false}
 when{loading->Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){CircularProgressIndicator()}
 signedInUser==null->AuthScreen(api,{user=it},connectionError)
 else->MainApp(api,signedInUser,onThemeToggle){user=null}}
}

@Composable private fun AuthScreen(api:SocialXApi,onSignedIn:(UserDto)->Unit,initialError:String?){
 var register by remember{mutableStateOf(false)}
 var forgotOpen by remember{mutableStateOf(false)}
 var forgotEmail by remember{mutableStateOf("")}
 var forgotBusy by remember{mutableStateOf(false)}
 var forgotMessage by remember{mutableStateOf<String?>(null)}
 var name by remember{mutableStateOf("")};var email by remember{mutableStateOf("")};var password by remember{mutableStateOf("")}
 var busy by remember{mutableStateOf(false)};var error by remember{mutableStateOf(initialError)}
 val scope= rememberCoroutineScope()
 Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(24.dp),verticalArrangement=Arrangement.Center){
  Text("SOCIALX",fontSize=31.sp,fontWeight=FontWeight.Black,letterSpacing=1.5.sp)
  Text("Connect. Create. Build.",color=MaterialTheme.colorScheme.onSurfaceVariant)
  Spacer(Modifier.height(34.dp))
  Text(if(register)"Create your account" else "Welcome back",fontSize=25.sp,fontWeight=FontWeight.Bold)
  Text("Sign in with your existing SOCIALX account.",color=MaterialTheme.colorScheme.onSurfaceVariant)
  Spacer(Modifier.height(20.dp))
  if(register){OutlinedTextField(name,{name=it;error=null},label={Text("Full name")},singleLine=true,modifier=Modifier.fillMaxWidth());Spacer(Modifier.height(10.dp))}
  OutlinedTextField(email,{email=it;error=null},label={Text("Email")},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Email),modifier=Modifier.fillMaxWidth())
  Spacer(Modifier.height(10.dp))
  OutlinedTextField(password,{password=it;error=null},label={Text("Password")},singleLine=true,visualTransformation=PasswordVisualTransformation(),modifier=Modifier.fillMaxWidth())
  if(error!=null){Spacer(Modifier.height(10.dp));Text(error!!,color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodySmall)}
  Spacer(Modifier.height(18.dp))
  Button(onClick={if(!busy){busy=true;error=null;scope.launch{try{
   val r=if(register)api.register(mapOf("name" to name.trim(),"email" to email.trim(),"password" to password)) else api.login(mapOf("email" to email.trim(),"password" to password))
   if(r.isSuccessful&&r.body()?.user!=null)onSignedIn(r.body()!!.user!!) else error=r.errorText()
  }catch(_:Exception){error="Network error. Please try again."};busy=false}}},enabled=!busy&&email.isNotBlank()&&password.isNotBlank()&&(!register||(name.trim().length>=2&&password.length>=10)),modifier=Modifier.fillMaxWidth().height(52.dp),shape=RoundedCornerShape(16.dp)){
   if(busy)CircularProgressIndicator(Modifier.size(20.dp),strokeWidth=2.dp) else Text(if(register)"Create account" else "Sign in")
  }
  if(!register)TextButton(onClick={forgotEmail=email;forgotMessage=null;forgotOpen=true},modifier=Modifier.align(Alignment.End)){Text("Forgot password?")}
  TextButton(onClick={register=!register;error=null},modifier=Modifier.align(Alignment.CenterHorizontally)){Text(if(register)"Already have an account? Sign in" else "New to SOCIALX? Create account")}
  if(forgotOpen)AlertDialog(onDismissRequest={if(!forgotBusy)forgotOpen=false},title={Text("Reset your password")},text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){Text("We'll email you a secure reset link if an account exists for this address.");OutlinedTextField(forgotEmail,{forgotEmail=it},singleLine=true,label={Text("Email address")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Email),modifier=Modifier.fillMaxWidth());if(forgotMessage!=null)Text(forgotMessage!!,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.primary)}},confirmButton={TextButton(enabled=forgotEmail.contains("@")&&!forgotBusy,onClick={scope.launch{forgotBusy=true;forgotMessage=null;try{val r=api.forgotPassword(mapOf("email" to forgotEmail.trim()));forgotMessage=if(r.isSuccessful)"If the account exists, a password reset email is on its way." else r.errorText()}catch(_:Exception){forgotMessage="Couldn't request a reset. Please try again."};forgotBusy=false}}){if(forgotBusy)CircularProgressIndicator(Modifier.size(16.dp),strokeWidth=2.dp)else Text("Send email")}},dismissButton={TextButton(onClick={forgotOpen=false},enabled=!forgotBusy){Text("Close")}})

 }
}

@Composable private fun MainApp(api:SocialXApi,user:UserDto,onThemeToggle:()->Unit,onSignedOut:()->Unit){
 var selected by remember{mutableStateOf(Destination.Home)}
 var headerMenuExpanded by remember{mutableStateOf(false)}
 var accountSettingsOpen by remember{mutableStateOf(false)}
 var deletePassword by remember{mutableStateOf("")}
 var deleteConfirmation by remember{mutableStateOf("")}
 var deleteBusy by remember{mutableStateOf(false)}
 var deleteError by remember{mutableStateOf<String?>(null)}
 var guideOpen by remember{mutableStateOf(false)}
 var guideStep by remember{mutableIntStateOf(0)}
 val guideSteps=listOf(
  "Your home feed brings together posts from creators and people you follow. Switch between Discover and Following to change what you see.",
  "Use Explore to find people, open profiles, check followers and follow creators whose work interests you.",
  "Create a post to share what you're learning, making or building. You can like, comment, repost, save or report a post.",
  "Messages lets you start direct and group conversations. Open a chat to manage nicknames and read-receipt preferences.",
  "Moments are quick updates. Your profile shows your posts and connections. Saved posts stay in your private library."
 )
 val scope= rememberCoroutineScope()
 val context=LocalContext.current
 suspend fun clearLocalChat(){withContext(Dispatchers.IO){LocalChatStore(context).clearUser(user.id)}}
 Scaffold(bottomBar={NavigationBar{Destination.entries.filter{it!=Destination.Notifications&&it!=Destination.Moments&&it!=Destination.Saved}.forEach{d->
  val icon=when(d){Destination.Home->Icons.Default.Home;Destination.Explore->Icons.Default.Explore;Destination.Create->Icons.Default.AddCircle;Destination.Messages->Icons.Default.ChatBubbleOutline;Destination.Profile->Icons.Default.Person;Destination.Moments->Icons.Default.AutoAwesome;Destination.Notifications->Icons.Default.Notifications;Destination.Saved->Icons.Default.Bookmark}
  NavigationBarItem(selected==d,{selected=d},{Icon(icon,d.label)},label=null,alwaysShowLabel=false)
 }}}){padding->
  Column(Modifier.fillMaxSize().padding(padding)){
   Row(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=6.dp),verticalAlignment=Alignment.CenterVertically){
    Text("SOCIALX",modifier=Modifier.weight(1f),fontSize=22.sp,fontWeight=FontWeight.Black,letterSpacing=1.2.sp,maxLines=1)
    IconButton(onClick=onThemeToggle){Icon(Icons.Default.Contrast,"Switch black / white theme")}
    IconButton(onClick={selected=Destination.Notifications}){Icon(Icons.Default.NotificationsNone,"Notifications")}
    Box{
     IconButton(onClick={headerMenuExpanded=true}){Icon(Icons.Default.MoreVert,"More options")}
     DropdownMenu(expanded=headerMenuExpanded,onDismissRequest={headerMenuExpanded=false}){
      DropdownMenuItem(text={Text("SOCIALX guide")},leadingIcon={Icon(Icons.Default.AutoAwesome,null)},onClick={headerMenuExpanded=false;guideStep=0;guideOpen=true})
      DropdownMenuItem(text={Text("Saved posts")},leadingIcon={Icon(Icons.Default.BookmarkBorder,null)},onClick={headerMenuExpanded=false;selected=Destination.Saved})
      DropdownMenuItem(text={Text("Moments")},leadingIcon={Icon(Icons.Default.AutoAwesome,null)},onClick={headerMenuExpanded=false;selected=Destination.Moments})
      DropdownMenuItem(text={Text("Settings & privacy")},leadingIcon={Icon(Icons.Default.Settings,null)},onClick={headerMenuExpanded=false;accountSettingsOpen=true})
      DropdownMenuItem(text={Text("Sign out")},leadingIcon={Icon(Icons.Default.Logout,null)},onClick={headerMenuExpanded=false;scope.launch{try{api.logout()}catch(_:Exception){};runCatching{clearLocalChat()};ApiClient.clearSession();onSignedOut()}})
     }
    }
   }
   if(guideOpen)AlertDialog(
    onDismissRequest={guideOpen=false},
    title={Text("Meet your SOCIALX guide")},
    text={Column(verticalArrangement=Arrangement.spacedBy(12.dp),horizontalAlignment=Alignment.CenterHorizontally){
     Box(Modifier.size(76.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),contentAlignment=Alignment.Center){
      Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(7.dp)){
       Row(horizontalArrangement=Arrangement.spacedBy(12.dp)){Box(Modifier.size(9.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onPrimaryContainer));Box(Modifier.size(9.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onPrimaryContainer))}
       Box(Modifier.width(22.dp).height(6.dp).clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.onPrimaryContainer))
      }
     }
     Text("Xylo",fontWeight=FontWeight.Bold,fontSize=20.sp)
     Text(guideSteps[guideStep],style=MaterialTheme.typography.bodyMedium)
     Text("${guideStep+1} of ${guideSteps.size}",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
    }},
    confirmButton={
     TextButton(onClick={
      if(guideStep<guideSteps.lastIndex){guideStep+=1}else{guideOpen=false}
     },content={Text(if(guideStep<guideSteps.lastIndex)"Next" else "Finish")})
    },
    dismissButton={
     TextButton(onClick={
      if(guideStep>0){guideStep-=1}else{guideOpen=false}
     },content={Text(if(guideStep>0)"Back" else "Close")})
    }
   )
   if(accountSettingsOpen)AlertDialog(
   onDismissRequest={if(!deleteBusy)accountSettingsOpen=false},
   title={Column(verticalArrangement=Arrangement.spacedBy(4.dp)){Text("Settings & privacy",fontSize=22.sp,fontWeight=FontWeight.Bold);Text("Make SOCIALX yours.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}},
   text={Column(Modifier.heightIn(max=520.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
    Surface(shape=RoundedCornerShape(18.dp),color=MaterialTheme.colorScheme.surfaceVariant.copy(alpha=.55f)){
     Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
      Row(verticalAlignment=Alignment.CenterVertically){Icon(Icons.Default.Contrast,null);Spacer(Modifier.width(12.dp));Column(Modifier.weight(1f)){Text("Appearance",fontWeight=FontWeight.SemiBold);Text("Switch between SOCIALX black and white.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)};TextButton(onClick=onThemeToggle){Text("Switch")}}
      HorizontalDivider()
      Row(verticalAlignment=Alignment.CenterVertically){Icon(Icons.Default.AutoAwesome,null);Spacer(Modifier.width(12.dp));Column(Modifier.weight(1f)){Text("Xylo app guide",fontWeight=FontWeight.SemiBold);Text("Revisit the interactive app tour.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)};TextButton(onClick={accountSettingsOpen=false;guideStep=0;guideOpen=true}){Text("Open")}}
      HorizontalDivider()
      Row(verticalAlignment=Alignment.CenterVertically){Icon(Icons.Default.Chat,null);Spacer(Modifier.width(12.dp));Column(Modifier.weight(1f)){Text("Messaging",fontWeight=FontWeight.SemiBold);Text("Themes, nicknames and read receipts.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)};TextButton(onClick={accountSettingsOpen=false;selected=Destination.Messages}){Text("Open")}}
     }
    }
    Text("ACCOUNT",style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.primary,fontWeight=FontWeight.Bold)
    Text("Password reset is available from the sign-in screen. Your account stays connected to the existing SOCIALX service.")
    Surface(shape=RoundedCornerShape(18.dp),color=MaterialTheme.colorScheme.errorContainer.copy(alpha=.35f)){
     Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){
      Text("Delete account",fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.error)
      Text("Permanently remove your account. This action cannot be undone.",style=MaterialTheme.typography.bodySmall)
      OutlinedTextField(deletePassword,{deletePassword=it;deleteError=null},label={Text("Current password")},singleLine=true,visualTransformation=PasswordVisualTransformation(),modifier=Modifier.fillMaxWidth())
      OutlinedTextField(deleteConfirmation,{deleteConfirmation=it;deleteError=null},label={Text("Type DELETE to confirm")},singleLine=true,modifier=Modifier.fillMaxWidth())
      if(deleteError!=null)Text(deleteError!!,color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodySmall)
     }
    }
   }},
   confirmButton={TextButton(enabled=!deleteBusy&&deletePassword.length>=10&&deleteConfirmation=="DELETE",onClick={scope.launch{deleteBusy=true;deleteError=null;try{val r=api.deleteAccount(mapOf("password" to deletePassword,"confirmation" to deleteConfirmation));if(r.isSuccessful){runCatching{clearLocalChat()};ApiClient.clearSession();onSignedOut()}else deleteError=r.errorText()}catch(_:Exception){deleteError="Couldn't delete the account. Check your connection and try again."};deleteBusy=false}}){if(deleteBusy)CircularProgressIndicator(Modifier.size(16.dp),strokeWidth=2.dp)else Text("Permanently delete",color=MaterialTheme.colorScheme.error)}},
   dismissButton={TextButton(enabled=!deleteBusy,onClick={accountSettingsOpen=false}){Text("Cancel")}}
  )
  when(selected){Destination.Home->FeedScreen(api);Destination.Saved->SavedPostsScreen(api);Destination.Explore->ExploreScreen(api);Destination.Create->CreateScreen(api);Destination.Profile->ProfileScreen(api,user);Destination.Messages->DmScreen(api,user);Destination.Moments->com.socialx.android.ui.MomentsScreen(api,user);Destination.Notifications->com.socialx.android.ui.NotificationsScreen(api)}
  }
 }
}

@Composable private fun FeedScreen(api:SocialXApi){
 var mode by remember{mutableStateOf("discover")};var posts by remember{mutableStateOf<List<PostDto>>(emptyList())}
 var busy by remember{mutableStateOf(true)};var error by remember{mutableStateOf<String?>(null)}
 val scope= rememberCoroutineScope()
 fun refresh(){scope.launch{busy=true;error=null;try{val r=api.posts(mode);if(r.isSuccessful)posts=r.body()?.posts.orEmpty() else error=r.errorText()}catch(_:Exception){error="Unable to load the feed. Check your connection."};busy=false}}
 LaunchedEffect(mode){refresh()}
 Column(Modifier.fillMaxSize()){
  Row(Modifier.padding(horizontal=14.dp),verticalAlignment=Alignment.CenterVertically){
   FilterChip(mode=="discover",{mode="discover"},label={Text("Discover")})
   Spacer(Modifier.width(8.dp));FilterChip(mode=="following",{mode="following"},label={Text("Following")})
   Spacer(Modifier.weight(1f));IconButton(onClick={refresh()}){Icon(Icons.Default.Refresh,"Refresh")}
  }
  when{
   busy&&posts.isEmpty()->Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){CircularProgressIndicator()}
   error!=null&&posts.isEmpty()->Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally){Text(error!!,color=MaterialTheme.colorScheme.error);TextButton(onClick={refresh()}){Text("Try again")}}
   posts.isEmpty()->Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){Text("No posts here yet. Share the first update.")}
   else->LazyColumn(contentPadding=PaddingValues(14.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){items(posts,key={it.feedItemId?:it.id}){post->
    var liked by remember(post.id){mutableStateOf(post.liked)};var likes by remember(post.id){mutableIntStateOf(post.likes)}
    PostCard(api,post,liked,likes){scope.launch{try{val r=api.like(post.id);if(r.isSuccessful){liked=(r.body()?.get("liked") as? Boolean)?:!liked;likes=(r.body()?.get("likes") as? Number)?.toInt()?:likes}}catch(_:Exception){}}}
   }}
  }
 }
}

@Composable private fun PostCard(api:SocialXApi,post:PostDto,liked:Boolean,likes:Int,onLike:()->Unit){
 var reposted by remember(post.id){mutableStateOf(post.reposted)}
 var saved by remember(post.id){mutableStateOf(post.saved)}
 var saveBusy by remember(post.id){mutableStateOf(false)}
 var reportOpen by remember{mutableStateOf(false)}
 var reportReason by remember{mutableStateOf("spam")}
 var reportDetails by remember{mutableStateOf("")}
 var reportBusy by remember{mutableStateOf(false)}
 var reportMessage by remember{mutableStateOf<String?>(null)}
 var repostCount by remember(post.id){mutableIntStateOf(post.repostCount)}
 var commentCount by remember(post.id){mutableIntStateOf(post.comments)}
 var showComments by remember{mutableStateOf(false)}
 var comments by remember{mutableStateOf<List<CommentDto>>(emptyList())}
 var commentsLoading by remember{mutableStateOf(false)}
 var commentDraft by remember{mutableStateOf("")}
 var commentError by remember{mutableStateOf<String?>(null)}
 var sendingComment by remember{mutableStateOf(false)}
 val scope= rememberCoroutineScope()
 suspend fun loadComments(){
  commentsLoading=true;commentError=null
  try{val r=api.comments(post.id);if(r.isSuccessful)comments=r.body()?.comments.orEmpty()else commentError=r.errorText()}
  catch(_:Exception){commentError="Couldn't load comments."}
  commentsLoading=false
 }
 suspend fun sendComment(){
  if(commentDraft.isBlank()||sendingComment)return
  sendingComment=true;commentError=null
  try{val r=api.addComment(post.id,mapOf("content" to commentDraft.trim()));if(r.isSuccessful){commentDraft="";commentCount+=1;loadComments()}else commentError=r.errorText()}
  catch(_:Exception){commentError="Couldn't publish your comment."}
  sendingComment=false
 }
 Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(14.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface)){
  Column(Modifier.padding(15.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
   Row(verticalAlignment=Alignment.CenterVertically){
    Box(Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),contentAlignment=Alignment.Center){Text((post.authorName?:"S").take(1).uppercase(),fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.onPrimaryContainer)}
    Spacer(Modifier.width(10.dp));Column(Modifier.weight(1f)){Text(post.authorName?:"SOCIALX member",fontWeight=FontWeight.SemiBold);Text("@"+(post.handle?:"member"),style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
    if(post.repostedByName!=null)Text("Reposted",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.primary)
    IconButton(onClick={reportOpen=true;reportMessage=null}){Icon(Icons.Default.Flag,"Report post")}
   }
   if(!post.repostNote.isNullOrBlank())Text(post.repostNote,fontWeight=FontWeight.Medium)
   if(!post.content.isNullOrBlank())Text(post.content,style=MaterialTheme.typography.bodyLarge)
   if(post.mediaType=="image"&&!post.mediaUrl.isNullOrBlank())AsyncImage(post.mediaUrl,"Post image",Modifier.fillMaxWidth().heightIn(max=360.dp).clip(RoundedCornerShape(14.dp)))
   HorizontalDivider(color=MaterialTheme.colorScheme.outlineVariant)
   Row(verticalAlignment=Alignment.CenterVertically){
    TextButton(onClick=onLike){Icon(if(liked)Icons.Default.Favorite else Icons.Default.FavoriteBorder,null,tint=if(liked)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant);Spacer(Modifier.width(5.dp));Text(likes.toString())}
    TextButton(onClick={showComments=true;scope.launch{loadComments()}}){Icon(Icons.Default.ModeComment,null);Spacer(Modifier.width(5.dp));Text(commentCount.toString())}
    TextButton(enabled=!saveBusy,onClick={scope.launch{saveBusy=true;try{val r=if(saved)api.unsavePost(mapOf("postId" to post.id))else api.savePost(mapOf("postId" to post.id));if(r.isSuccessful)saved=!saved}catch(_:Exception){};saveBusy=false}}){Icon(if(saved)Icons.Default.Bookmark else Icons.Default.BookmarkBorder,null,tint=if(saved)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant);Text(if(saved)"Saved" else "Save")}
    TextButton(onClick={scope.launch{try{val r=if(reposted)api.removeRepost(post.id)else api.repost(post.id,mapOf("note" to ""));if(r.isSuccessful){reposted=r.body()?.reposted?:!reposted;repostCount=r.body()?.count?:repostCount}}catch(_:Exception){}}}){Icon(Icons.Default.Repeat,null,tint=if(reposted)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant);Spacer(Modifier.width(5.dp));Text(repostCount.toString())}
   }
  }
 }

 if(reportOpen)AlertDialog(
  onDismissRequest={if(!reportBusy)reportOpen=false},
  title={Text("Report this post")},
  text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
   Text("Choose the reason that best describes the issue. Reports are private.")
   listOf("spam" to "Spam","harassment" to "Harassment","hate_or_abuse" to "Hate or abuse","impersonation" to "Impersonation","inappropriate_content" to "Inappropriate content","scam_or_fraud" to "Scam or fraud","other" to "Other").forEach{(value,label)->
    Row(verticalAlignment=Alignment.CenterVertically,modifier=Modifier.fillMaxWidth().clickable{reportReason=value}){RadioButton(selected=reportReason==value,onClick={reportReason=value});Text(label)}
   }
   OutlinedTextField(reportDetails,{reportDetails=it.take(1000)},label={Text("Additional details (optional)")},modifier=Modifier.fillMaxWidth(),maxLines=3)
   if(reportMessage!=null)Text(reportMessage!!,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.error)
  }},
  confirmButton={TextButton(enabled=!reportBusy,onClick={scope.launch{reportBusy=true;reportMessage=null;try{val r=api.reportContent(mapOf("targetType" to "post","targetId" to post.id,"reason" to reportReason,"details" to reportDetails));if(r.isSuccessful){reportOpen=false;reportDetails=""}else reportMessage=r.errorText()}catch(_:Exception){reportMessage="Couldn't submit the report. Try again."};reportBusy=false}}){if(reportBusy)CircularProgressIndicator(Modifier.size(16.dp),strokeWidth=2.dp)else Text("Submit report")}},
  dismissButton={TextButton(enabled=!reportBusy,onClick={reportOpen=false}){Text("Cancel")}}
 )

 if(showComments)AlertDialog(onDismissRequest={showComments=false},title={Text("Comments · $commentCount")},text={
  Column(verticalArrangement=Arrangement.spacedBy(10.dp)){
   when{
    commentsLoading&&comments.isEmpty()->Box(Modifier.fillMaxWidth().height(100.dp),contentAlignment=Alignment.Center){CircularProgressIndicator()}
    comments.isEmpty()->Text("No comments yet. Start the conversation.",color=MaterialTheme.colorScheme.onSurfaceVariant)
    else->LazyColumn(Modifier.fillMaxWidth().heightIn(max=240.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
     items(comments,key={it.id}){comment->
      Column(verticalArrangement=Arrangement.spacedBy(2.dp)){
       Row(verticalAlignment=Alignment.CenterVertically){Text(comment.authorName?:"SOCIALX member",fontWeight=FontWeight.SemiBold);Spacer(Modifier.width(6.dp));Text("@"+(comment.handle?:"member"),style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
       Text(comment.content,style=MaterialTheme.typography.bodyMedium)
      }
     }
    }
   }
   if(commentError!=null)Text(commentError!!,color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodySmall)
   OutlinedTextField(commentDraft,{commentDraft=it.take(1000)},modifier=Modifier.fillMaxWidth(),placeholder={Text("Write a comment…")},maxLines=3)
  }
 },confirmButton={TextButton(enabled=commentDraft.isNotBlank()&&!sendingComment,onClick={scope.launch{sendComment()}}){if(sendingComment)CircularProgressIndicator(Modifier.size(16.dp),strokeWidth=2.dp)else Text("Send")}},dismissButton={TextButton(onClick={showComments=false}){Text("Close")}})
}


@Composable private fun SavedPostsScreen(api:SocialXApi){
 var posts by remember{mutableStateOf<List<PostDto>>(emptyList())}
 var loading by remember{mutableStateOf(true)}
 var error by remember{mutableStateOf<String?>(null)}
 val scope= rememberCoroutineScope()
 fun refresh(){scope.launch{loading=true;error=null;try{val r=api.savedPosts();if(r.isSuccessful)posts=r.body()?.posts.orEmpty()else error=r.errorText()}catch(_:Exception){error="Couldn't load saved posts. Check your connection."};loading=false}}
 LaunchedEffect(Unit){refresh()}
 Column(Modifier.fillMaxSize()){
  Row(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically){
   Column(Modifier.weight(1f)){Text("Saved posts",fontSize=25.sp,fontWeight=FontWeight.Bold);Text("Your private reading list",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
   IconButton(onClick={ { refresh() } }){Icon(Icons.Default.Refresh,"Refresh saved posts")}
  }
  when{
   loading&&posts.isEmpty()->Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){CircularProgressIndicator()}
   error!=null&&posts.isEmpty()->Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally){Text(error!!,color=MaterialTheme.colorScheme.error);TextButton(onClick={ { refresh() } }){Text("Try again")}}
   posts.isEmpty()->Column(Modifier.fillMaxSize().padding(28.dp),verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally){Icon(Icons.Default.BookmarkBorder,null,Modifier.size(42.dp),tint=MaterialTheme.colorScheme.onSurfaceVariant);Spacer(Modifier.height(12.dp));Text("Nothing saved yet",fontWeight=FontWeight.SemiBold);Text("Save useful posts from your feed and they’ll appear here.",color=MaterialTheme.colorScheme.onSurfaceVariant)}
   else->LazyColumn(contentPadding=PaddingValues(14.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){items(posts,key={it.id}){post->var liked by remember(post.id){mutableStateOf(post.liked)};var likes by remember(post.id){mutableIntStateOf(post.likes)};PostCard(api,post,liked,likes){scope.launch{try{val r=api.like(post.id);if(r.isSuccessful){liked=(r.body()?.get("liked") as? Boolean)?:!liked;likes=(r.body()?.get("likes") as? Number)?.toInt()?:likes}}catch(_:Exception){}}}}}
  }
 }
}

@Composable private fun ExploreScreen(api:SocialXApi){
 var query by remember{mutableStateOf("")};var members by remember{mutableStateOf<List<MemberDto>>(emptyList())};var error by remember{mutableStateOf<String?>(null)}
 var selectedMember by remember{mutableStateOf<MemberDto?>(null)}
 val scope= rememberCoroutineScope()
 fun search(q:String){scope.launch{try{val r=api.discover(q);if(r.isSuccessful){members=r.body()?.members.orEmpty();error=null}else error=r.errorText()}catch(_:Exception){error="Search failed. Check your connection."}}}
 LaunchedEffect(Unit){search("")}
 if(selectedMember!=null){PublicMemberProfileScreen(api,selectedMember!!,{selectedMember=null});return}
 Column(Modifier.fillMaxSize().padding(14.dp)){
  Text("Discover people",fontSize=25.sp,fontWeight=FontWeight.Bold)
  Text("Find creators, follow their work and connect.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
  Spacer(Modifier.height(10.dp))
  OutlinedTextField(query,{query=it},label={Text("Find people")},singleLine=true,modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(18.dp),leadingIcon={Icon(Icons.Default.Search,null)})
  Button(onClick={search(query)},modifier=Modifier.padding(top=8.dp)){Text("Search")}
  if(error!=null)Text(error!!,color=MaterialTheme.colorScheme.error)
  LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp),contentPadding=PaddingValues(bottom=20.dp)){
   items(members,key={it.id}){m->
    var following by remember(m.id){mutableStateOf(m.isFollowing)}
    Card(Modifier.fillMaxWidth().clickable{selectedMember=m},shape=RoundedCornerShape(18.dp)){Row(Modifier.padding(14.dp),verticalAlignment=Alignment.CenterVertically){
     if(!m.avatarUrl.isNullOrBlank())AsyncImage(m.avatarUrl,null,Modifier.size(52.dp).clip(CircleShape)) else Box(Modifier.size(52.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),contentAlignment=Alignment.Center){Text(m.name.take(1),fontWeight=FontWeight.Bold)}
     Spacer(Modifier.width(12.dp));Column(Modifier.weight(1f)){Text(m.name,fontWeight=FontWeight.SemiBold);Text("@"+(m.username?:"member"),style=MaterialTheme.typography.labelSmall);Text(m.followers.toString()+" followers",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
     TextButton(onClick={scope.launch{try{val r=api.toggleFollow(m.id);if(r.isSuccessful)following=r.body()?.following?:following}catch(_:Exception){}}}){Text(if(following)"Following" else "Follow")}
    }}
   }
  }
 }
}

@Composable private fun PublicMemberProfileScreen(api:SocialXApi,member:MemberDto,onBack:()->Unit){
 var profile by remember{mutableStateOf<ProfileDto?>(null)}
 var posts by remember{mutableStateOf<List<PostDto>>(emptyList())}
 var followers by remember{mutableStateOf<List<MemberDto>>(emptyList())}
 var following by remember{mutableStateOf(member.isFollowing)}
 var showFollowers by remember{mutableStateOf(false)}
 var loading by remember{mutableStateOf(true)}
 var error by remember{mutableStateOf<String?>(null)}
 val scope= rememberCoroutineScope()
 LaunchedEffect(member.id){try{val r=api.publicProfile(member.username.orEmpty());if(r.isSuccessful){profile=r.body()?.profile;posts=r.body()?.posts.orEmpty()}else error=r.errorText()}catch(_:Exception){error="Couldn't load this profile."};loading=false}
 Column(Modifier.fillMaxSize()){
  Row(Modifier.fillMaxWidth().padding(horizontal=8.dp,vertical=6.dp),verticalAlignment=Alignment.CenterVertically){IconButton(onClick=onBack){Icon(Icons.Default.ArrowBack,"Back")};Text("Profile",fontSize=22.sp,fontWeight=FontWeight.Bold)}
  if(loading)Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){CircularProgressIndicator()}
  else if(profile==null)Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){Text(error?:"Profile unavailable",color=MaterialTheme.colorScheme.error)}
  else LazyColumn(contentPadding=PaddingValues(horizontal=16.dp,vertical=8.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
   item{
    Card(shape=RoundedCornerShape(22.dp)){Column(Modifier.fillMaxWidth().padding(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
     Box(Modifier.fillMaxWidth().height(116.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceVariant))
     Row(verticalAlignment=Alignment.CenterVertically){
      if(!profile?.avatarUrl.isNullOrBlank())AsyncImage(profile?.avatarUrl,null,Modifier.size(84.dp).clip(CircleShape))else Box(Modifier.size(84.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),contentAlignment=Alignment.Center){Text(member.name.take(1),fontSize=28.sp,fontWeight=FontWeight.Bold)}
      Spacer(Modifier.width(12.dp));Column(Modifier.weight(1f)){Text(member.name,fontSize=22.sp,fontWeight=FontWeight.Bold);Text("@"+(profile?.username?:member.username.orEmpty()),color=MaterialTheme.colorScheme.primary,fontWeight=FontWeight.SemiBold);if(!profile?.headline.isNullOrBlank())Text(profile?.headline.orEmpty(),style=MaterialTheme.typography.bodySmall)}
     }
     if(!profile?.bio.isNullOrBlank())Text(profile?.bio.orEmpty())
     if(!profile?.college.isNullOrBlank())Text(profile?.college.orEmpty(),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
     Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly){
      Column(horizontalAlignment=Alignment.CenterHorizontally){Text(posts.size.toString(),fontWeight=FontWeight.Bold,fontSize=19.sp);Text("Posts",style=MaterialTheme.typography.labelSmall)}
      Column(Modifier.clickable{showFollowers=true},horizontalAlignment=Alignment.CenterHorizontally){Text(member.followers.toString(),fontWeight=FontWeight.Bold,fontSize=19.sp);Text("Followers",color=MaterialTheme.colorScheme.primary,style=MaterialTheme.typography.labelSmall)}
     }
     Button(onClick={scope.launch{try{val r=api.toggleFollow(member.id);if(r.isSuccessful)following=r.body()?.following?:following}catch(_:Exception){}}},modifier=Modifier.fillMaxWidth()){Text(if(following)"Following" else "Follow")}
    }}
   }
   if(posts.isEmpty())item{Text("No public posts yet.",color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.padding(18.dp))}
   items(posts,key={it.id}){post->Card(shape=RoundedCornerShape(16.dp)){Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){Text(post.content.orEmpty());if(post.mediaType=="image"&&!post.mediaUrl.isNullOrBlank())AsyncImage(post.mediaUrl,"Post image",Modifier.fillMaxWidth().heightIn(max=320.dp).clip(RoundedCornerShape(12.dp)));Text("Likes "+post.likes+"   ·   "+post.comments+" comments",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}}}
  }
 }
 if(showFollowers)AlertDialog(onDismissRequest={showFollowers=false},title={Text("Followers")},text={
  Column {
   LaunchedEffect(member.id){try{val r=api.connections(member.id,"followers");if(r.isSuccessful)followers=r.body()?.members.orEmpty()}catch(_:Exception){}}
   if(followers.isEmpty())Text("No followers to show yet.")else LazyColumn(Modifier.heightIn(max=320.dp)){items(followers,key={it.id}){f->Row(Modifier.fillMaxWidth().padding(vertical=6.dp),verticalAlignment=Alignment.CenterVertically){if(!f.avatarUrl.isNullOrBlank())AsyncImage(f.avatarUrl,null,Modifier.size(38.dp).clip(CircleShape));Spacer(Modifier.width(8.dp));Column{Text(f.name,fontWeight=FontWeight.SemiBold);Text("@"+(f.username?:"member"),style=MaterialTheme.typography.labelSmall)}}}}
  }
 },confirmButton={TextButton(onClick={showFollowers=false}){Text("Close")}})
}

@Composable private fun CreateScreen(api:SocialXApi){
 var content by remember{mutableStateOf("")};var busy by remember{mutableStateOf(false)};var message by remember{mutableStateOf<String?>(null)}
 val scope= rememberCoroutineScope()
 Column(Modifier.fillMaxSize().padding(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
  Text("Create a post",fontSize=24.sp,fontWeight=FontWeight.Bold)
  OutlinedTextField(content,{content=it;message=null},modifier=Modifier.fillMaxWidth().weight(1f,false),minLines=5,label={Text("What are you building or learning?")})
  if(message!=null)Text(message!!,color=MaterialTheme.colorScheme.primary)
  Button(enabled=content.isNotBlank()&&!busy,onClick={scope.launch{busy=true;try{val r=api.createPost(mapOf("content" to content.trim()));if(r.isSuccessful){content="";message="Your post was published."}else message=r.errorText()}catch(_:Exception){message="Couldn't publish. Try again."};busy=false}},modifier=Modifier.fillMaxWidth().height(50.dp)){
   if(busy)CircularProgressIndicator(Modifier.size(18.dp),strokeWidth=2.dp)else Text("Publish post")
  }
 }
}

@Composable private fun ProfileScreen(api:SocialXApi,user:UserDto){
 var profile by remember{mutableStateOf<ProfileDto?>(null)}
 var profilePosts by remember{mutableStateOf<List<PostDto>>(emptyList())}
 var projects by remember{mutableStateOf<List<ProjectDto>>(emptyList())}
 var loading by remember{mutableStateOf(true)}
 var error by remember{mutableStateOf<String?>(null)}
 var editing by remember{mutableStateOf(false)}
 var saving by remember{mutableStateOf(false)}
 var username by remember{mutableStateOf("")};var headline by remember{mutableStateOf("")};var bio by remember{mutableStateOf("")};var college by remember{mutableStateOf("")};var avatarUrl by remember{mutableStateOf("")}
 var tab by remember{mutableStateOf("posts")}
 var connectionType by remember{mutableStateOf<String?>(null)}
 var connectionMembers by remember{mutableStateOf<List<MemberDto>>(emptyList())}
 var connectionsLoading by remember{mutableStateOf(false)}
 var connectionsError by remember{mutableStateOf<String?>(null)}
 val scope= rememberCoroutineScope()
 fun applyProfile(p:ProfileDto?){profile=p;username=p?.username.orEmpty();headline=p?.headline.orEmpty();bio=p?.bio.orEmpty();college=p?.college.orEmpty();avatarUrl=p?.avatarUrl.orEmpty()}
 suspend fun reload(){
  loading=true;error=null
  try{
   val base=api.profile()
   if(!base.isSuccessful){error=base.errorText();loading=false;return}
   val p=base.body()?.profile
   if(p!=null){val detail=api.publicProfile(p.username.orEmpty());if(detail.isSuccessful){applyProfile(detail.body()?.profile?:p);profilePosts=detail.body()?.posts.orEmpty();projects=detail.body()?.projects.orEmpty()}else{applyProfile(p);error=detail.errorText()}}
   else error="Your profile is not available."
  }catch(_:Exception){error="Unable to load your profile. Check your connection."}
  loading=false
 }
 LaunchedEffect(Unit){reload()}
 fun openConnections(type:String){
  connectionType=type;connectionsLoading=true;connectionsError=null;connectionMembers=emptyList()
  scope.launch{try{val r=api.connections(user.id,type);if(r.isSuccessful)connectionMembers=r.body()?.members.orEmpty() else connectionsError=r.errorText()}catch(_:Exception){connectionsError="Couldn't load this list."};connectionsLoading=false}
 }
 Column(Modifier.fillMaxSize()){
  Row(Modifier.fillMaxWidth().padding(horizontal=18.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically){
   Column(Modifier.weight(1f)){Text("Profile",fontSize=26.sp,fontWeight=FontWeight.Bold);Text("Your corner of SOCIALX",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
   IconButton(onClick={scope.launch{reload()}}){Icon(Icons.Default.Refresh,"Refresh profile")}
   OutlinedButton(onClick={editing=true},enabled=!loading){Icon(Icons.Default.Edit,null);Spacer(Modifier.width(6.dp));Text("Edit")}
  }
  if(loading)Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){CircularProgressIndicator()}
  else if(profile==null)Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){Column(horizontalAlignment=Alignment.CenterHorizontally){Text(error?:"Profile unavailable",color=MaterialTheme.colorScheme.error);TextButton(onClick={scope.launch{reload()}}){Text("Try again")}}}
  else LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(start=16.dp,end=16.dp,bottom=24.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
   item{
    Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(22.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface)){
     Column(Modifier.fillMaxWidth().padding(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
      Box(Modifier.fillMaxWidth().height(96.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceVariant))
      Row(verticalAlignment=Alignment.CenterVertically){
       if(!profile?.avatarUrl.isNullOrBlank())AsyncImage(profile?.avatarUrl,null,Modifier.size(88.dp).clip(CircleShape))
       else Box(Modifier.size(88.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),contentAlignment=Alignment.Center){Text(user.name.take(1).uppercase(),fontSize=30.sp,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.onPrimaryContainer)}
       Spacer(Modifier.width(14.dp));Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){
        Text(user.name,fontSize=23.sp,fontWeight=FontWeight.Bold)
        Text("@"+(profile?.username?: "set_username"),color=MaterialTheme.colorScheme.primary,fontWeight=FontWeight.SemiBold)
        if(!profile?.headline.isNullOrBlank())Text(profile?.headline.orEmpty(),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
       }
      }
      if(!profile?.bio.isNullOrBlank())Text(profile?.bio.orEmpty(),style=MaterialTheme.typography.bodyMedium)
      if(!profile?.college.isNullOrBlank()||!profile?.course.isNullOrBlank())Row(verticalAlignment=Alignment.CenterVertically){Icon(Icons.Default.School,null,tint=MaterialTheme.colorScheme.onSurfaceVariant);Spacer(Modifier.width(7.dp));Text(listOfNotNull(profile?.college,profile?.course).joinToString(" · "),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
      if(!profile?.websiteUrl.isNullOrBlank())Text(profile?.websiteUrl.orEmpty(),color=MaterialTheme.colorScheme.primary,style=MaterialTheme.typography.bodySmall)
      HorizontalDivider(color=MaterialTheme.colorScheme.outlineVariant)
      Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly){
       Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally){Text(profilePosts.size.coerceAtLeast(profile?.postCount?:0).toString(),fontWeight=FontWeight.Bold,fontSize=19.sp);Text("Posts",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
       Column(Modifier.weight(1f).clickable{openConnections("followers")},horizontalAlignment=Alignment.CenterHorizontally){Text(profile?.followers.toString(),fontWeight=FontWeight.Bold,fontSize=19.sp);Text("Followers",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.primary)}
       Column(Modifier.weight(1f).clickable{openConnections("following")},horizontalAlignment=Alignment.CenterHorizontally){Text(profile?.following.toString(),fontWeight=FontWeight.Bold,fontSize=19.sp);Text("Following",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.primary)}
      }
     }
    }
   }
   item{
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
     listOf("posts" to "Posts","projects" to "Projects").forEach{(key,label)->FilterChip(selected=tab==key,onClick={tab=key},label={Text(label)},modifier=Modifier.weight(1f))}
    }
   }
   if(tab=="posts"){
    if(profilePosts.isEmpty())item{Box(Modifier.fillMaxWidth().padding(28.dp),contentAlignment=Alignment.Center){Column(horizontalAlignment=Alignment.CenterHorizontally){Icon(Icons.Default.GridOn,null,modifier=Modifier.size(36.dp),tint=MaterialTheme.colorScheme.outline);Text("Your posts will appear here",fontWeight=FontWeight.SemiBold);Text("Share an update to start building your profile.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}}}
    items(profilePosts,key={it.id}){p->Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(16.dp)){Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){Text(p.content.orEmpty(),style=MaterialTheme.typography.bodyLarge);if(p.mediaType=="image"&&!p.mediaUrl.isNullOrBlank())AsyncImage(p.mediaUrl,"Post image",Modifier.fillMaxWidth().heightIn(max=300.dp).clip(RoundedCornerShape(12.dp)));Text("♥  ${p.likes}     Comments  ${p.comments}",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}}}
   }else{
    if(projects.isEmpty())item{Box(Modifier.fillMaxWidth().padding(28.dp),contentAlignment=Alignment.Center){Text("Projects you share will appear here.",color=MaterialTheme.colorScheme.onSurfaceVariant)}}
    items(projects,key={it.id}){project->Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(16.dp)){Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){Text(project.title,fontWeight=FontWeight.Bold,fontSize=18.sp);if(!project.summary.isNullOrBlank())Text(project.summary!!);Text(listOfNotNull(project.category,project.status).joinToString(" · "),style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.primary);Text("${project.updateCount} updates",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}}}
   }
   if(error!=null)item{Text(error!!,color=MaterialTheme.colorScheme.error)}
  }
 }
 if(editing)AlertDialog(onDismissRequest={if(!saving)editing=false},title={Text("Edit profile")},text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
  OutlinedTextField(username,{username=it.take(24)},label={Text("Username")},singleLine=true)
  OutlinedTextField(headline,{headline=it.take(100)},label={Text("Headline")},singleLine=true)
  OutlinedTextField(bio,{bio=it.take(500)},label={Text("About you")},minLines=3,maxLines=4)
  OutlinedTextField(college,{college=it.take(120)},label={Text("School / college")},singleLine=true)
  OutlinedTextField(avatarUrl,{avatarUrl=it.take(500)},label={Text("Profile photo URL (HTTPS)")},singleLine=true)
  if(error!=null)Text(error!!,color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodySmall)
 }},confirmButton={TextButton(enabled=!saving&&username.trim().length>=3,onClick={scope.launch{saving=true;error=null;try{val r=api.updateProfile(mapOf("username" to username.trim().removePrefix("@"),"headline" to headline.trim(),"bio" to bio.trim(),"college" to college.trim(),"avatarUrl" to avatarUrl.trim(),"isDiscoverable" to true));if(r.isSuccessful){editing=false;reload()}else error=r.errorText()}catch(_:Exception){error="Couldn't save your profile."};saving=false}}){if(saving)CircularProgressIndicator(Modifier.size(16.dp),strokeWidth=2.dp)else Text("Save changes")}},dismissButton={TextButton(onClick={editing=false},enabled=!saving){Text("Cancel")}})
 if(connectionType!=null)AlertDialog(onDismissRequest={connectionType=null},title={Text(if(connectionType=="followers")"Followers" else "Following")},text={
  when{connectionsLoading->Box(Modifier.fillMaxWidth().height(100.dp),contentAlignment=Alignment.Center){CircularProgressIndicator()};connectionsError!=null->Text(connectionsError!!,color=MaterialTheme.colorScheme.error);connectionMembers.isEmpty()->Text(if(connectionType=="followers")"No followers yet." else "Not following anyone yet.");else->LazyColumn(Modifier.fillMaxWidth().heightIn(max=360.dp)){items(connectionMembers,key={it.id}){member->Row(Modifier.fillMaxWidth().padding(vertical=8.dp),verticalAlignment=Alignment.CenterVertically){if(!member.avatarUrl.isNullOrBlank())AsyncImage(member.avatarUrl,null,Modifier.size(42.dp).clip(CircleShape))else Box(Modifier.size(42.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),contentAlignment=Alignment.Center){Text(member.name.take(1).uppercase())};Spacer(Modifier.width(10.dp));Column(Modifier.weight(1f)){Text(member.name,fontWeight=FontWeight.SemiBold);Text("@${member.username?: "member"}",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant);if(!member.headline.isNullOrBlank())Text(member.headline!!,style=MaterialTheme.typography.bodySmall)};if(!member.isFollowing)Text("Member",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.outline)}}}}
 },confirmButton={TextButton(onClick={connectionType=null}){Text("Close")}})
}
@Composable private fun InfoScreen(title:String,message:String){Box(Modifier.fillMaxSize().padding(24.dp),contentAlignment=Alignment.Center){Column(horizontalAlignment=Alignment.CenterHorizontally){Icon(Icons.Default.AutoAwesome,null,tint=MaterialTheme.colorScheme.primary,modifier=Modifier.size(42.dp));Spacer(Modifier.height(12.dp));Text(title,fontSize=24.sp,fontWeight=FontWeight.Bold);Text(message,color=MaterialTheme.colorScheme.onSurfaceVariant)}}}
