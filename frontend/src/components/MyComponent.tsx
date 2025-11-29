const MyComponent = () => {
    const data: any = 10;

    const handleClick = () => {
        console.log('I have clicked the button', data)
    }
    return (
        <div>
            <button onClick={handleClick} >CLick</button>
        </div>
    )
}
export default MyComponent