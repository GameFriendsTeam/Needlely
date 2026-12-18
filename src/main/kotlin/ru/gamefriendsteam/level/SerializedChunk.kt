package ru.gamefriendsteam.level

import io.netty.buffer.ByteBuf

class SerializedChunk(val subChunkCount: Int, val data: ByteBuf)
