import java.util.concurrent.atomic.AtomicReference

class Solution(val env: Environment) : Lock<Solution.Node> {
    private val tail = AtomicReference<Node?>(null)

    override fun lock(): Node {
        val node = Node()
        val pred = tail.getAndSet(node) ?: return node.apply { locked.set(false) }

        pred.next.set(node)
        while (node.locked.get()) env.park()
        return node
    }

    override fun unlock(node: Node) {
        var nextNode: Node?
        do {
            nextNode = node.next.get()
        } while (nextNode == null && !tail.compareAndSet(node, null))

        nextNode?.let {
            it.locked.set(false)
            env.unpark(it.thread)
            node.next.set(null)
        }
    }

    class Node {
        val thread: Thread = Thread.currentThread()
        val locked: AtomicReference<Boolean> = AtomicReference(true)
        val next: AtomicReference<Node?> = AtomicReference(null)
    }
}