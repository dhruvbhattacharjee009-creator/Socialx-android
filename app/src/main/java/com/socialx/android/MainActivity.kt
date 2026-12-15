package com.socialx.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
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

private enum class Destination(val label:String){Home("Home"),Explore("Explore"),Create("Create"),Messages("Messages"),Profile("Profile")}
class MainActivity:ComponentActivity(){
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);val api=ApiClient.api(applicationContext);setContent{SocialXTheme{SocialXRoot(api)}}}
}

@Composable private fun SocialXRoot(api:SocialXApi){
 var user by remember{mutableStateOf<UserDto?>(null)}
 val signedInUser = user
 var loading by remember{mutableStateOf(true)}
 var connectionError by remember{mutableStateOf<String?>(null)}
 LaunchedEffect(Unit){try{val r=api.me();if(r.isSuccessful)user=r.body()?.user else if(r.code()!=401)connectionError=r.errorText()}catch(_:Exception){connectionError="Can't connect to SOCIALX. Check your internet connection."};loading=false}
 when{loading->Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){CircularProgressIndicator()}
 signedInUser==null->AuthScreen(api,{user=it},connectionError)
 else->MainApp(api,signedInUser){user=null}}
}

@Composable private fun AuthScreen(api:SocialXApi,onSignedIn:(UserDto)->Unit,initialError:String?){
 var register by remember{mutableStateOf(false)}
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
  }catch(_:Exception){error="Network error. Please try again."};busy=false}}},enabled=!busy&&email.isNotBlank()&&password.isNotBlank()&&(!register||name.trim().length>=2),modifier=Modifier.fillMaxWidth().height(52.dp),shape=RoundedCornerShape(16.dp)){
   if(busy)CircularProgressIndicator(Modifier.size(20.dp),strokeWidth=2.dp) else Text(if(register)"Create account" else "Sign in")
  }
  TextButton(onClick={register=!register;error=null},modifier=Modifier.align(Alignment.CenterHorizontally)){Text(if(register)"Already have an account? Sign in" else "New to SOCIALX? Create account")}
 }
}

@Composable private fun MainApp(api:SocialXApi,user:UserDto,onSignedOut:()->Unit){
 var selected by remember{mutableStateOf(Destination.Home)}
 val scope= rememberCoroutineScope()
 Scaffold(bottomBar={NavigationBar{Destination.entries.forEach{d->
  val icon=when(d){Destination.Home->Icons.Default.Home;Destination.Explore->Icons.Default.Explore;Destination.Create->Icons.Default.AddCircle;Destination.Messages->Icons.Default.ChatBubbleOutline;Destination.Profile->Icons.Default.Person}
  NavigationBarItem(selected==d,{selected=d},{Icon(icon,d.label)},label={Text(d.label)})
 }}}){padding->
  Column(Modifier.fillMaxSize().padding(padding)){
   Row(Modifier.fillMaxWidth().padding(horizontal=18.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically){
    Column(Modifier.weight(1f)){Text("SOCIALX",fontSize=22.sp,fontWeight=FontWeight.Black,letterSpacing=1.2.sp);Text("Connect. Create. Build.",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
    Text(user.name,style=MaterialTheme.typography.labelMedium)
    IconButton(onClick={scope.launch{try{api.logout()}catch(_:Exception){};ApiClient.clearSession();onSignedOut()}}){Icon(Icons.Default.Logout,"Sign out")}
   }
   when(selected){Destination.Home->FeedScreen(api);Destination.Explore->ExploreScreen(api);Destination.Create->CreateScreen(api);Destination.Profile->ProfileScreen(api,user);Destination.Messages->DmScreen(api,user)}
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
    PostCard(post,liked,likes){scope.launch{try{val r=api.like(post.id);if(r.isSuccessful){liked=(r.body()?.get("liked") as? Boolean)?:!liked;likes=(r.body()?.get("likes") as? Number)?.toInt()?:likes}}catch(_:Exception){}}}
   }}
  }
 }
}

@Composable private fun PostCard(post:PostDto,liked:Boolean,likes:Int,onLike:()->Unit){
 Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(20.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface)){
  Column(Modifier.padding(15.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
   Row(verticalAlignment=Alignment.CenterVertically){
    Box(Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),contentAlignment=Alignment.Center){Text((post.authorName?:"S").take(1).uppercase(),fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.onPrimaryContainer)}
    Spacer(Modifier.width(10.dp));Column(Modifier.weight(1f)){Text(post.authorName?:"SOCIALX member",fontWeight=FontWeight.SemiBold);Text("@"+(post.handle?:"member"),style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
    if(post.repostedByName!=null)Text("Reposted",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.primary)
   }
   if(!post.repostNote.isNullOrBlank())Text(post.repostNote,fontWeight=FontWeight.Medium)
   if(!post.content.isNullOrBlank())Text(post.content,style=MaterialTheme.typography.bodyLarge)
   if(post.mediaType=="image"&&!post.mediaUrl.isNullOrBlank())AsyncImage(post.mediaUrl,"Post image",Modifier.fillMaxWidth().heightIn(max=360.dp).clip(RoundedCornerShape(14.dp)))
   HorizontalDivider(color=MaterialTheme.colorScheme.outlineVariant)
   Row(verticalAlignment=Alignment.CenterVertically){
    TextButton(onClick=onLike){Icon(if(liked)Icons.Default.Favorite else Icons.Default.FavoriteBorder,null,tint=if(liked)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant);Spacer(Modifier.width(5.dp));Text(likes.toString())}
    Spacer(Modifier.width(10.dp));Icon(Icons.Default.ModeComment,null,tint=MaterialTheme.colorScheme.onSurfaceVariant);Spacer(Modifier.width(5.dp));Text(post.comments.toString())
    Spacer(Modifier.width(18.dp));Icon(Icons.Default.Repeat,null,tint=MaterialTheme.colorScheme.onSurfaceVariant);Spacer(Modifier.width(5.dp));Text(post.repostCount.toString())
   }
  }
 }
}

@Composable private fun ExploreScreen(api:SocialXApi){
 var query by remember{mutableStateOf("")};var members by remember{mutableStateOf<List<MemberDto>>(emptyList())};var error by remember{mutableStateOf<String?>(null)}
 val scope= rememberCoroutineScope()
 fun search(q:String){scope.launch{try{val r=api.discover(q);if(r.isSuccessful){members=r.body()?.members.orEmpty();error=null}else error=r.errorText()}catch(_:Exception){error="Search failed. Check your connection."}}}
 LaunchedEffect(Unit){search("")}
 Column(Modifier.fillMaxSize().padding(14.dp)){
  OutlinedTextField(query,{query=it},label={Text("Find people")},singleLine=true,modifier=Modifier.fillMaxWidth())
  Button(onClick={search(query)},modifier=Modifier.padding(top=8.dp)){Text("Search")}
  if(error!=null)Text(error!!,color=MaterialTheme.colorScheme.error)
  LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp)){
   items(members,key={it.id}){m->
    var following by remember(m.id){mutableStateOf(m.isFollowing)}
    Card(Modifier.fillMaxWidth()){Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically){
     if(!m.avatarUrl.isNullOrBlank())AsyncImage(m.avatarUrl,null,Modifier.size(42.dp).clip(CircleShape)) else Box(Modifier.size(42.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),contentAlignment=Alignment.Center){Text(m.name.take(1))}
     Spacer(Modifier.width(10.dp));Column(Modifier.weight(1f)){Text(m.name,fontWeight=FontWeight.SemiBold);Text("@"+(m.username?:"member")+" · "+m.followers+" followers",style=MaterialTheme.typography.labelSmall)}
     TextButton(onClick={scope.launch{try{val r=api.toggleFollow(m.id);if(r.isSuccessful)following=r.body()?.following?:following}catch(_:Exception){}}}){Text(if(following)"Following" else "Follow")}
    }}
   }
  }
 }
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
 var profile by remember{mutableStateOf<ProfileDto?>(null)};var error by remember{mutableStateOf<String?>(null)}
 LaunchedEffect(Unit){try{val r=api.profile();if(r.isSuccessful)profile=r.body()?.profile else error=r.errorText()}catch(_:Exception){error="Unable to load profile."}}
 val p = profile
 Column(Modifier.fillMaxSize().padding(22.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
  if(!p?.avatarUrl.isNullOrBlank())AsyncImage(p?.avatarUrl,null,Modifier.size(88.dp).clip(CircleShape))
  Text(user.name,fontSize=25.sp,fontWeight=FontWeight.Bold);Text(user.email,color=MaterialTheme.colorScheme.onSurfaceVariant)
  Text("@"+(p?.username?:"loading"),color=MaterialTheme.colorScheme.primary)
  if(!p?.headline.isNullOrBlank())Text(p?.headline.orEmpty())
  if(!p?.bio.isNullOrBlank())Text(p?.bio.orEmpty())
  if(!p?.college.isNullOrBlank())Text(p?.college.orEmpty())
  if(error!=null)Text(error!!,color=MaterialTheme.colorScheme.error)
 }
}
@Composable private fun InfoScreen(title:String,message:String){Box(Modifier.fillMaxSize().padding(24.dp),contentAlignment=Alignment.Center){Column(horizontalAlignment=Alignment.CenterHorizontally){Icon(Icons.Default.AutoAwesome,null,tint=MaterialTheme.colorScheme.primary,modifier=Modifier.size(42.dp));Spacer(Modifier.height(12.dp));Text(title,fontSize=24.sp,fontWeight=FontWeight.Bold);Text(message,color=MaterialTheme.colorScheme.onSurfaceVariant)}}}
