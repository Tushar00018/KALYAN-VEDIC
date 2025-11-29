const MyComponent = () => {

    const handleClick = () => {
        console.log('I have clicked the button')
    }
    return (
        <div>
            <button onClick={handleClick} >CLick</button>
        </div>
    )
}
export default MyComponent