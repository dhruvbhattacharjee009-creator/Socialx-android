package com.socialx.android.data
import com.google.gson.annotations.SerializedName
data class ParticipantDto(val id:String,val name:String,val username:String?=null,@SerializedName("avatar_url") val avatarUrl:String?=null,val nickname:String?=null)
data class ConversationDto(val id:String,val type:String="direct",val title:String?=null,@SerializedName("updated_at") val updatedAt:String?=null,@SerializedName("last_message") val lastMessage:String?=null,@SerializedName("last_message_at") val lastMessageAt:String?=null,val participants:List<ParticipantDto> = emptyList())
data class ConversationsResponse(val conversations:List<ConversationDto> = emptyList(),val error:String?=null)
data class ConversationCreatedResponse(@SerializedName("conversationId") val conversationId:String?=null,val existing:Boolean=false,val error:String?=null)
data class MessageDto(val id:String,val content:String,@SerializedName("created_at") val createdAt:String?=null,@SerializedName("expires_at") val expiresAt:String?=null,@SerializedName("sender_id") val senderId:String,@SerializedName("sender_name") val senderName:String?=null,@SerializedName("sender_avatar_url") val senderAvatarUrl:String?=null,@SerializedName("sender_handle") val senderHandle:String?=null,val seen:Boolean=false)
data class MessagesResponse(val messages:List<MessageDto> = emptyList(),val error:String?=null)
data class SentMessageResponse(val message:MessageDto?=null,val error:String?=null)
data class NicknameResponse(val nickname:String?=null,val member:ParticipantDto?=null,val error:String?=null)
data class ReadReceiptSettings(val readReceiptsEnabled:Boolean=true,val error:String?=null)
