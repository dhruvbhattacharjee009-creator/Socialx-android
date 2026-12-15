package com.socialx.android.data
import com.google.gson.annotations.SerializedName
data class UserDto(val id:String,val name:String,val email:String)
data class AuthResponse(val user:UserDto?,val error:String?=null)
data class ProfileDto(val username:String?=null,val headline:String?=null,val bio:String?=null,val college:String?=null,@SerializedName("avatar_url") val avatarUrl:String?=null)
data class ProfileResponse(val profile:ProfileDto?,val user:UserDto?=null,val error:String?=null)
data class PostDto(val id:String,@SerializedName("feed_item_id") val feedItemId:String?=null,val content:String?=null,@SerializedName("media_url") val mediaUrl:String?=null,@SerializedName("media_type") val mediaType:String?=null,@SerializedName("author_id") val authorId:String?=null,@SerializedName("author_name") val authorName:String?=null,val handle:String?=null,val likes:Int=0,val comments:Int=0,@SerializedName("repost_count") val repostCount:Int=0,val liked:Boolean=false,val saved:Boolean=false,val reposted:Boolean=false,@SerializedName("reposted_by_name") val repostedByName:String?=null,@SerializedName("repost_note") val repostNote:String?=null)
data class FeedResponse(val posts:List<PostDto> = emptyList(),val error:String?=null)
data class MembersResponse(val members:List<MemberDto> = emptyList(),val error:String?=null)
data class MemberDto(val id:String,val name:String,val username:String?=null,val headline:String?=null,val college:String?=null,@SerializedName("avatar_url") val avatarUrl:String?=null,val followers:Int=0,@SerializedName("is_following") val isFollowing:Boolean=false)
data class FollowResponse(val following:Boolean=false,val error:String?=null)
