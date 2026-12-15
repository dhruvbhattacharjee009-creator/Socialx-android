package com.socialx.android.data

import com.google.gson.annotations.SerializedName

data class UserDto(val id: String, val name: String, val email: String)
data class AuthResponse(val user: UserDto? = null, val error: String? = null)

data class FeedResponse(val posts: List<PostDto> = emptyList(), val error: String? = null)
data class PostDto(
    val id: String,
    @SerializedName("feed_item_id") val feedItemId: String? = null,
    val content: String? = null,
    @SerializedName("media_url") val mediaUrl: String? = null,
    @SerializedName("media_type") val mediaType: String? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("reposted_by") val repostedBy: String? = null,
    @SerializedName("reposted_by_name") val repostedByName: String? = null,
    @SerializedName("repost_note") val repostNote: String? = null,
    @SerializedName("author_id") val authorId: String? = null,
    @SerializedName("author_name") val authorName: String? = null,
    val handle: String? = null,
    val headline: String? = null,
    val likes: Int = 0,
    val comments: Int = 0,
    @SerializedName("repost_count") val repostCount: Int = 0,
    val liked: Boolean = false,
    val saved: Boolean = false,
    val reposted: Boolean = false
)

data class ProfileResponse(val profile: ProfileDto? = null, val user: UserDto? = null, val error: String? = null)
data class PublicProfileResponse(val profile: ProfileDto? = null, val posts: List<PostDto> = emptyList(), val projects: List<ProjectDto> = emptyList(), val error: String? = null)
data class ProjectDto(val id:String,val title:String,val summary:String?=null,val category:String?=null,val status:String?=null,@SerializedName("looking_for") val lookingFor:String?=null,@SerializedName("update_count") val updateCount:Int=0)
data class ProfileDto(
    val username: String? = null,
    val headline: String? = null,
    val bio: String? = null,
    val college: String? = null,
    val course: String? = null,
    @SerializedName("graduation_year") val graduationYear: String? = null,
    @SerializedName("avatar_url") val avatarUrl: String? = null,
    @SerializedName("cover_url") val coverUrl: String? = null,
    @SerializedName("website_url") val websiteUrl: String? = null,
    @SerializedName("is_discoverable") val isDiscoverable: Boolean = true,
    @SerializedName("followers_count") val followers: Int = 0,
    @SerializedName("following_count") val following: Int = 0,
    @SerializedName("posts_count") val postCount: Int = 0
)
data class MembersResponse(val members: List<MemberDto> = emptyList(), val error: String? = null)
data class MemberDto(
    val id: String,
    val name: String,
    val username: String? = null,
    val headline: String? = null,
    val college: String? = null,
    @SerializedName("avatar_url") val avatarUrl: String? = null,
    val followers: Int = 0,
    @SerializedName("is_following") val isFollowing: Boolean = false
)
data class FollowResponse(val following: Boolean = false, val error: String? = null)

data class CommentsResponse(val comments: List<CommentDto> = emptyList(), val error: String? = null)
data class CommentDto(
    val id: String,
    val content: String,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("author_name") val authorName: String? = null,
    val handle: String? = null
)
data class NewCommentResponse(val comment: CommentDto? = null, val error: String? = null)
data class RepostResponse(val reposted: Boolean = false, val count: Int = 0, val error: String? = null)

data class NotificationsResponse(val notifications:List<NotificationDto> = emptyList(),val unread:Int = 0,val error:String?=null)
data class NotificationDto(val id:String,val type:String?=null,@SerializedName("entity_id") val entityId:String?=null,@SerializedName("read_at") val readAt:String?=null,@SerializedName("created_at") val createdAt:String?=null,@SerializedName("actor_name") val actorName:String?=null,@SerializedName("actor_username") val actorUsername:String?=null)
data class MomentsResponse(val moments:List<MomentDto> = emptyList(),val error:String?=null)
data class CreatedMomentResponse(val moment:MomentDto?=null,val error:String?=null)
data class MomentDto(val id:String,val content:String?=null,@SerializedName("media_url") val mediaUrl:String?=null,@SerializedName("media_type") val mediaType:String?=null,@SerializedName("created_at") val createdAt:String?=null,@SerializedName("expires_at") val expiresAt:String?=null,@SerializedName("author_id") val authorId:String?=null,@SerializedName("author_name") val authorName:String?=null,val handle:String?=null,@SerializedName("avatar_url") val avatarUrl:String?=null,@SerializedName("viewer_count") val viewerCount:Int=0,val viewed:Boolean=false,@SerializedName("reaction_count") val reactionCount:Int=0,@SerializedName("my_reaction") val myReaction:String?=null)
